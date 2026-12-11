package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementLoadCompletion;
import io.github.kevinkowalczyk.adventara.bootstrap.config.AppConfig;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUnlockUseCase;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStateQueryService;
import io.github.kevinkowalczyk.adventara.campaign.application.service.PlayerQuestScopeService;
import io.github.kevinkowalczyk.adventara.playerdata.application.service.PlayerLoginService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataLoader;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestProgressStore;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestCatalogService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestLifecycleService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestProgressService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusMaintenanceService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusQueryService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusWriter;
import io.github.kevinkowalczyk.adventara.quest.domain.definition.registry.QuestRegistry;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.adapter.CampaignQuestPlayabilityAdapter;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.adapter.SkillRequirementContextSource;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.QuestDefinitionSynchronizer;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.registry.InMemoryQuestDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.listener.ExplorationQuestProgressListener;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.listener.QuestLifecycleEventListener;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.listener.QuestProgressListener;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.listener.SkillLevelQuestUnlockListener;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.skills.application.service.SkillQueryService;
import java.util.List;
import org.greenrobot.eventbus.EventBus;

/**
 * The quest feature's services, caches and DAOs wired by hand on one {@link TestDatabase}, the way
 * Spring wires them in production, without Spring.
 *
 * <p>The quest definitions are loaded from the YAML fixtures by {@link QuestDefinitionFixtures},
 * and the definitions are synchronized into the database as plugin startup does. Domain events go
 * through a real Greenrobot bus, so the quest listeners react to posted events exactly as in
 * production. The player-data stack and login path are real too; the campaign and achievement
 * collaborators do nothing, because the quest fixtures contain no campaigns or achievements.</p>
 *
 * <pre>{@code
 * @RegisterExtension
 * final TestDatabase database = TestDatabase.inMemory();
 * private final QuestServicesFixture quests = QuestServicesFixture.daoIntegrationQuests(database);
 * }</pre>
 */
public final class QuestServicesFixture {

    public final PlayerDataPersistenceFixture persistence;
    public final EventBus eventBus;
    public final QuestRegistry registry;
    public final QuestCatalogService catalog;
    public final QuestDefinitionSynchronizer synchronizer;
    public final QuestLogRepository statusStore;
    public final QuestProgressStore progressStore;
    public final QuestStatusQueryService statusQuery;
    public final QuestStatusMaintenanceService statusAdministration;
    public final QuestProgressService progress;
    public final QuestLifecycleService lifecycle;
    public final PlayerLoginService logins;

    private QuestServicesFixture(TestDatabase database, List<String> questResourceNames) {
        persistence = PlayerDataPersistenceFixture.create(database);
        statusStore = persistence.questStatusCache;
        progressStore = persistence.questProgressCache;

        eventBus = new AppConfig().eventBus();
        DomainEventPublisher publisher = new GreenrobotDomainEventPublisher(eventBus);
        DomainEventSubscriptions subscriptions = new GreenrobotDomainEventSubscriptions(eventBus);

        registry = QuestDefinitionFixtures.registry(questResourceNames);
        catalog = new QuestCatalogService(new InMemoryQuestDefinitionSource(registry));
        synchronizer = new QuestDefinitionSynchronizer(catalog, persistence.daos.questDefinitions);
        // Plugin startup synchronizes the definitions before any player data is loaded.
        synchronizer.synchronize();

        statusQuery = new QuestStatusQueryService(statusStore);
        QuestStatusWriter statusWriter = new QuestStatusWriter(statusStore, publisher);
        statusAdministration = new QuestStatusMaintenanceService(
                catalog, statusStore, persistence.daos.questStatuses, statusWriter);
        progress = new QuestProgressService(progressStore, catalog, publisher);

        // Quest scope without campaigns: every quest is standalone and therefore playable.
        var campaigns = new InMemoryCampaignRepository(List.of(), catalog.allQuests().keySet());
        var scope = new PlayerQuestScopeService(
                statusQuery,
                new CampaignStateQueryService(persistence.campaignCache),
                campaigns,
                catalog);
        // No quest test uses skill requirements, so the experience curve is a flat stub.
        var skills = new SkillQueryService(persistence.skillCache, level -> 0L);

        lifecycle = new QuestLifecycleService(
                catalog,
                statusStore,
                statusWriter,
                progress,
                new SkillRequirementContextSource(skills),
                new CampaignQuestPlayabilityAdapter(scope),
                publisher);

        new QuestLifecycleEventListener(subscriptions, lifecycle, lifecycle).registerEventHandlers();
        new QuestProgressListener(subscriptions, progress).registerEventHandlers();
        new ExplorationQuestProgressListener(subscriptions, progress).registerEventHandlers();
        new SkillLevelQuestUnlockListener(subscriptions, lifecycle).registerEventHandlers();

        CampaignStatusInitializer noCampaigns = playerId -> { };
        CampaignUnlockUseCase noCampaignUnlocks = playerId -> { };
        AchievementLoadCompletion noAchievements = playerId -> { };
        PlayerDataLoader loader = new PlayerDataLoader(
                publisher,
                statusAdministration,
                new TestPlatformTaskScheduler(),
                lifecycle,
                noCampaigns,
                noCampaignUnlocks,
                persistence.coordinator,
                noAchievements);
        logins = new PlayerLoginService(persistence.coordinator, persistence.persistence, loader);
    }

    /** Quests of {@code quests/dao-integration}: the village story used by DAO and service tests. */
    public static QuestServicesFixture daoIntegrationQuests(TestDatabase database) {
        return new QuestServicesFixture(database, QuestDefinitionFixtures.DAO_INTEGRATION_RESOURCES);
    }

    /** Quests directly inside {@code quests}: the small TestQuest set with TestQuest-2 depending on TestQuest-1. */
    public static QuestServicesFixture topLevelQuests(TestDatabase database) {
        return new QuestServicesFixture(database, QuestDefinitionFixtures.topLevelResources());
    }
}
