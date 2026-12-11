package io.github.kevinkowalczyk.adventara.campaign.integration;

import io.github.kevinkowalczyk.adventara.bootstrap.config.AppConfig;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignLifecycleService;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStateQueryService;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStatusInitializationService;
import io.github.kevinkowalczyk.adventara.campaign.application.service.PlayerQuestScopeService;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.listener.CampaignListener;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusInitializer;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestCatalogService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestLifecycleService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestProgressService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusMaintenanceService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusQueryService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusWriter;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.adapter.CampaignQuestPlayabilityAdapter;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.QuestDefinitionSynchronizer;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.listener.QuestLifecycleEventListener;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.listener.QuestProgressListener;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataPersistenceFixture;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;

/**
 * The campaign and quest lifecycle wired by hand on one {@link TestDatabase}: the real caches, DAOs,
 * persistence services, lifecycle services, progress tracking and the EventBus listeners that connect
 * them. Campaign and quest definitions are in-memory fixtures, and the YAML loaders are not involved.
 */
final class CampaignTestFixture {

    final PlayerDataPersistenceFixture persistence;
    final EventBus eventBus;
    final CampaignRepository campaignRepository;
    final QuestCatalogQuery questCatalog;
    final PlayerCampaignStateReader campaignState;
    final QuestStatusQuery questStatuses;
    final QuestProgressService questProgress;
    final QuestLifecycleService questLifecycle;
    final CampaignLifecycleService campaignLifecycle;
    final CampaignStatusInitializer campaignStatusInitializer;
    final QuestStatusInitializer questStatusInitializer;

    private CampaignTestFixture(TestDatabase database, List<Campaign> campaigns, Set<QuestId> standaloneQuests,
            List<Quest> quests) {
        persistence = PlayerDataPersistenceFixture.create(database);
        eventBus = new AppConfig().eventBus();
        DomainEventPublisher publisher = new GreenrobotDomainEventPublisher(eventBus);
        DomainEventSubscriptions subscriptions = new GreenrobotDomainEventSubscriptions(eventBus);

        campaignRepository = new InMemoryCampaignRepository(campaigns, standaloneQuests);
        questCatalog = new QuestCatalogService(new InMemoryQuestDefinitions(quests));
        campaignState = new CampaignStateQueryService(persistence.campaignCache);
        questStatuses = new QuestStatusQueryService(persistence.questStatusCache);

        QuestStatusWriter questStatusWriter = new QuestStatusWriter(persistence.questStatusCache, publisher);
        questProgress = new QuestProgressService(persistence.questProgressCache, questCatalog, publisher);
        questLifecycle = new QuestLifecycleService(
                questCatalog,
                persistence.questStatusCache,
                questStatusWriter,
                questProgress,
                (player, completed, npcId) -> new RequirementContext(completed, List.of(), npcId),
                new CampaignQuestPlayabilityAdapter(new PlayerQuestScopeService(
                        questStatuses, campaignState, campaignRepository, questCatalog)),
                publisher);
        campaignLifecycle = new CampaignLifecycleService(
                persistence.campaignCache, campaignRepository, questLifecycle, publisher);
        campaignStatusInitializer = new CampaignStatusInitializationService(
                campaignRepository, persistence.campaignCache, persistence.daos.campaigns);
        questStatusInitializer = new QuestStatusMaintenanceService(
                questCatalog, persistence.questStatusCache, persistence.daos.questStatuses, questStatusWriter);

        // Startup order of the plugin: quest definitions are stored before any player data is loaded.
        new QuestDefinitionSynchronizer(questCatalog, persistence.daos.questDefinitions).synchronize();

        subscriptions.register(new CampaignListener(subscriptions, campaignLifecycle, campaignLifecycle));
        subscriptions.register(new QuestLifecycleEventListener(subscriptions, questLifecycle, questLifecycle));
        subscriptions.register(new QuestProgressListener(subscriptions, questProgress));
    }

    /** A fixture over the given campaign and quest definitions, with the standalone quests not gated by a campaign. */
    static CampaignTestFixture create(TestDatabase database, List<Campaign> campaigns,
            Set<QuestId> standaloneQuests, List<Quest> quests) {
        return new CampaignTestFixture(database, campaigns, standaloneQuests, quests);
    }

    PlayerDataPersistenceService persistenceService() {
        return persistence.persistence;
    }

    /** Joins the player and loads the persisted player data into the caches, like a login does. */
    void load(UUID player) {
        PlayerLogins.joinAndLoad(persistence.coordinator, persistence.persistence, player).join();
    }

    /** Loads the player, then applies the initial campaign and quest unlock rules without saving. */
    void initializePlayerData(UUID player) {
        load(player);
        questStatusInitializer.initializeMissing(player);
        campaignStatusInitializer.initializeMissing(player);
        campaignLifecycle.unlockEligibleCampaigns(player);
        questLifecycle.unlockEligible(player);
    }
}
