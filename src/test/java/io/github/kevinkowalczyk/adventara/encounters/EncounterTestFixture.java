package io.github.kevinkowalczyk.adventara.encounters;

import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.PluginShutdown;
import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementLoadCompletion;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUnlockUseCase;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterDefinitionSource;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterOutcomeService;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterSessionService;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterStatusQueryService;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.loader.EncounterLoader;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.mapper.EncounterMapper;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry.EncounterDefinitionRegistrar;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry.EncounterRegistry;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidatorImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterFieldsRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterSpawnRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterWavesRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.listener.EncounterOutcomeListener;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.listener.EncounterStartListener;
import io.github.kevinkowalczyk.adventara.playerdata.application.service.PlayerLoginService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataLoader;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataUnloader;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusInitializer;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerDataPersistenceFixture;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import io.github.kevinkowalczyk.adventara.testsupport.TestEncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.testsupport.TestEncounterStartFeedback;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.testsupport.TestQuestSourceCatalog;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletionStage;
import org.greenrobot.eventbus.EventBus;

/**
 * The encounter feature wired by hand, the way Spring wires it in production: the player-data
 * persistence stack and lifecycle, the encounter services, and the event listeners that connect
 * them, all on one {@link TestDatabase} and one {@link EventBus}.
 *
 * <p>Listeners are registered on creation, as their {@code @PostConstruct} methods would do. Use
 * {@link #registry(EncounterLoader, List)} to build the definition catalogue from YAML or from an
 * inline loader. Platform boundaries are fakes: the test owns the spawner, the scheduler and the
 * start feedback.
 */
public final class EncounterTestFixture {

    public final PlayerDataPersistenceFixture player;
    public final EventBus eventBus = new EventBus();
    public final DomainEventPublisher events = new GreenrobotDomainEventPublisher(eventBus);
    public final DomainEventSubscriptions subscriptions = new GreenrobotDomainEventSubscriptions(eventBus);
    public final TestPlatformTaskScheduler scheduler = new TestPlatformTaskScheduler();
    public final TestEncounterStartFeedback feedback = new TestEncounterStartFeedback();
    public final EncounterSessionService sessions;
    public final EncounterOutcomeService outcomes;
    public final EncounterStatusQueryService statusQueries;
    public final EncounterOutcomeListener outcomeListener;
    public final EncounterStartListener startListener;
    public final PlayerDataLoader loader;
    public final PlayerLoginService logins;
    public final PlayerDataUnloader unloader;
    public final PluginShutdown shutdown;
    public final EncounterDefinitionRegistrar registrar;

    private EncounterTestFixture(TestDatabase database, EncounterDefinitionSource definitions,
                                 EncounterEntitySpawner spawner) {
        SessionsTermination termination = new SessionsTermination();
        player = PlayerDataPersistenceFixture.builder(database)
                .encounterSessions(termination)
                .build();

        outcomes = new EncounterOutcomeService(player.encounterCache, events);
        statusQueries = new EncounterStatusQueryService(player.encounterCache);
        outcomeListener = new EncounterOutcomeListener(subscriptions, events, outcomes, player.coordinator);
        sessions = new EncounterSessionService(definitions, spawner, scheduler, events,
                player.coordinator, outcomeListener, feedback);
        termination.target = sessions;
        startListener = new EncounterStartListener(subscriptions, sessions);

        loader = new PlayerDataLoader(events, mock(QuestStatusInitializer.class), scheduler,
                mock(QuestUnlockUseCase.class), mock(CampaignStatusInitializer.class),
                mock(CampaignUnlockUseCase.class), player.coordinator, mock(AchievementLoadCompletion.class));
        logins = new PlayerLoginService(player.coordinator, player.persistence, loader);
        unloader = new PlayerDataUnloader(subscriptions, player.persistence);
        shutdown = new PluginShutdown(player.questProgress, player.questStatuses, player.skills,
                player.campaigns, player.discoveries, player.encounters, sessions);
        registrar = new EncounterDefinitionRegistrar(definitions, player.daos.encounterDefinitions);

        outcomeListener.registerEventHandlers();
        startListener.registerEventHandlers();
        unloader.registerEventHandlers();
    }

    /**
     * The whole encounter stack on {@code database}, with inline database work, a fake spawner and
     * the given definition catalogue.
     */
    public static EncounterTestFixture create(TestDatabase database, EncounterDefinitionSource definitions,
                                              EncounterEntitySpawner spawner) {
        return new EncounterTestFixture(database, definitions, spawner);
    }

    /** Same as {@link #create} with the in-memory fake spawner. */
    public static EncounterTestFixture create(TestDatabase database, EncounterDefinitionSource definitions) {
        return create(database, definitions, new TestEncounterEntitySpawner());
    }

    /** Builds the definition catalogue from the given loader, validated with the production rules. */
    public static EncounterRegistry registry(EncounterLoader loader, List<String> resourceNames) {
        var validator = new EncounterValidatorImpl(List.of(new EncounterFieldsRule(),
                new EncounterSpawnRule(), new EncounterWavesRule(TestQuestSourceCatalog.vanilla())));
        return new EncounterRegistry(loader, validator, new EncounterMapper(), resourceNames);
    }

    /** Session termination that forwards to the session service, which is built after the stack. */
    private static final class SessionsTermination implements EncounterSessionTermination {

        private EncounterSessionTermination target;

        @Override
        public CompletionStage<Void> stopForPlayer(UUID playerId, long playerGeneration) {
            return target.stopForPlayer(playerId, playerGeneration);
        }

        @Override
        public CompletionStage<Void> shutdownSessions() {
            return target.shutdownSessions();
        }
    }
}
