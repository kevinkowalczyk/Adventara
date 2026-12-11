package io.github.kevinkowalczyk.adventara.encounters.infrastructure.lifecycle;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStartFeedback;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterOutcomeService;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterStatusQueryService;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.PluginShutdown;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.persistence.AchievementPersistenceService;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterSessionService;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterSessionService;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDao;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceService;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.listener.EncounterOutcomeListener;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.mapper.EncounterMapper;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser.EncounterParserYamlImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry.EncounterDefinitionRegistrar;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry.EncounterRegistry;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidatorImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterFieldsRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterSpawnRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterWavesRule;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataUnloader;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTestConfig;
import io.github.kevinkowalczyk.adventara.testsupport.TestEncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.testsupport.TestQuestSourceCatalog;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Profile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

@ActiveProfiles("encounter-outcomes-test")
@ContextConfiguration(classes = EncounterOutcomesIntegrationTest.TestConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
public class EncounterOutcomesIntegrationTest extends DatabaseIntegrationTest {
    private final UUID player = UUID.randomUUID();
    @Autowired private EncounterSessionService encounters;
    @Autowired private PlayerDataPersistenceService persistence;

    @Autowired
    private PlayerLoadCoordinator playerLoads;
    @Autowired private EncounterCache cache;
    @Autowired private EncounterDao dao;
    @Autowired private EncounterDefinitionRegistrar registrar;
    @Autowired private EventBus events;
    @Autowired private TestEncounterEntitySpawner spawner;
    @Autowired private PluginShutdown shutdown;
    private CompletableFuture<Void> leave;
    private CompletableFuture<Boolean> rejoin;
    private boolean deferredDuringDispatch;

    @BeforeEach
    void setUp() {
        // The shared database base clears rows before each test, so repeat startup registration.
        registrar.registerDefinitions();
        events.register(this);
    }

    @Test
    void freshYamlDefinition_ShouldLoadDefaultAndPersistCompletionAcrossRejoin() {
        // Arrange
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_definitions"))).isEqualTo(1);
        PlayerLogins.joinAndLoad(playerLoads, persistence, player).join();
        var initial = cache.get(player, EncounterId.of("rescue"));
        encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
        UUID entity = encounters.findSession(EncounterId.of("rescue")).orElseThrow().entityIds().iterator().next();
        // Act
        encounters.enemyDefeated(entity);
        persistence.saveAndRemove(player).join();
        PlayerLogins.joinAndLoad(playerLoads, persistence, player).join();
        // Assert
        assertThat(initial).contains(EncounterStatus.INCOMPLETE);
        assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.COMPLETED);
        assertThat(dao.readPlayerEncounters(player).statuses())
                .containsEntry(EncounterId.of("rescue"), EncounterStatus.COMPLETED);
    }

    @Test
    void domainPlayerLeft_ShouldPersistQueuedOutcomeBeforeCacheRemoval() {
        // Arrange
        PlayerLogins.joinAndLoad(playerLoads, persistence, player).join();
        encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
        // Act
        events.post(new PlayerLeftEvent(player));
        // Assert
        assertThat(cache.getAll(player).statuses()).isEmpty();
        assertThat(dao.readPlayerEncounters(player).statuses())
                .containsEntry(EncounterId.of("rescue"), EncounterStatus.FAILED);
        assertThat(spawner.spawnedEntities()).isEmpty();
    }

    @Test
    void rejoinWhileResultIsQueued_ShouldSaveOldOutcomeBeforeNewCachePublication() {
        // Arrange
        PlayerLogins.joinAndLoad(playerLoads, persistence, player).join();
        encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
        // Act
        events.post("leave-and-rejoin");
        // Assert
        assertThat(deferredDuringDispatch).isTrue();
        assertThat(leave).isCompleted();
        assertThat(rejoin.join()).isTrue();
        assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.FAILED);
        assertThat(dao.readPlayerEncounters(player).statuses())
                .containsEntry(EncounterId.of("rescue"), EncounterStatus.FAILED);
    }

    @Test
    void lateOldSessionEvent_ShouldNotModifyTheReloadedPlayer() {
        // Arrange
        var old = PlayerLogins.join(playerLoads, player);
        PlayerLogins.load(persistence, old).join();
        encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
        UUID oldSession = encounters.findSession(EncounterId.of("rescue")).orElseThrow().id();
        persistence.saveAndRemove(player).join();
        PlayerLogins.joinAndLoad(playerLoads, persistence, player).join();
        // Act
        events.post(new EncounterFinishedEvent(oldSession, player, EncounterId.of("rescue"),
                old.generation(), EncounterOutcome.COMPLETED));
        // Assert
        assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.FAILED);
        assertThat(dao.readPlayerEncounters(player).statuses())
                .containsEntry(EncounterId.of("rescue"), EncounterStatus.FAILED);
    }

    @Test
    void oldLeaveGeneration_ShouldNotStopANewAttempt() {
        // Arrange
        var old = PlayerLogins.join(playerLoads, player);
        PlayerLogins.load(persistence, old).join();
        persistence.saveAndRemove(player).join();
        PlayerLogins.joinAndLoad(playerLoads, persistence, player).join();
        encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
        UUID currentSession = encounters.findSession(EncounterId.of("rescue")).orElseThrow().id();
        // Act
        encounters.stopForPlayer(player, old.generation()).toCompletableFuture().join();
        // Assert
        assertThat(encounters.findSession(EncounterId.of("rescue"))).get()
                .extracting(session -> session.id()).isEqualTo(currentSession);
        assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.INCOMPLETE);
    }

    @Test
    void shutdown_ShouldSaveFailureBeforeWaitingForEntityCleanup() {
        // Arrange
        PlayerLogins.joinAndLoad(playerLoads, persistence, player).join();
        encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
        CompletableFuture<Void> removal = new CompletableFuture<>();
        doReturn(removal).when(spawner).remove(any());
        // Act
        shutdown.preDestroy();
        // Assert
        assertThat(removal).isNotDone();
        assertThat(dao.readPlayerEncounters(player).statuses())
                .containsEntry(EncounterId.of("rescue"), EncounterStatus.FAILED);
        assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.FAILED);
        removal.complete(null);
        assertThat(encounters.findSession(EncounterId.of("rescue"))).isEmpty();
    }

    @Subscribe
    public void onRejoin(String ignored) {
        leave = persistence.saveAndRemove(player);
        rejoin = PlayerLogins.joinAndLoad(playerLoads, persistence, player);
        deferredDuringDispatch = !leave.isDone() && !rejoin.isDone();
    }

    @Profile("encounter-outcomes-test")
    @Configuration(proxyBeanMethods = false)
    @Import({DatabaseIntegrationTestConfig.class, PlayerDataCache.class,
            PlayerLoadCoordinator.class, EncounterCache.class,
            EncounterDefinitionRegistrar.class, EncounterPersistenceService.class,
            EncounterOutcomeService.class, EncounterStatusQueryService.class,
            EncounterOutcomeListener.class, EncounterSessionService.class,
            PlayerDataPersistenceService.class, PlayerDataUnloader.class, PluginShutdown.class})
    public static class TestConfig {
        @Bean
        EventBus events() {
            return new EventBus();
        }

        @Bean
        DomainEventPublisher domainEventPublisher(EventBus eventBus) {
            return new GreenrobotDomainEventPublisher(eventBus);
        }

        @Bean
        DomainEventSubscriptions domainEventSubscriptions(EventBus eventBus) {
            return new GreenrobotDomainEventSubscriptions(eventBus);
        }

        @Bean
        TestEncounterEntitySpawner spawner() {
            return spy(new TestEncounterEntitySpawner());
        }

        @Bean
        EncounterStartFeedback startFeedback() {
            return (player, result) -> { };
        }

        @Bean
        PlatformTaskScheduler scheduler() {
            return new TestPlatformTaskScheduler();
        }

        @Bean
        DatabaseWorker databaseWorker() {
            return DatabaseWorkers.inline();
        }

        @Bean
        EncounterRegistry registry() {
            String yaml = """
                    id: rescue
                    spawn:
                      world: world
                      center:
                        x: 10
                        z: 20
                      radius: 8
                    waves:
                      - enemies:
                          - target: minecraft:zombie
                            amount: 1
                    timeout-seconds: 180
                    """;
            var parser = new EncounterParserYamlImpl();
            return new EncounterRegistry(names -> List.of(parser.parse(new ByteArrayInputStream(
                    yaml.getBytes(StandardCharsets.UTF_8)))), new EncounterValidatorImpl(List.of(
                    new EncounterFieldsRule(), new EncounterSpawnRule(), new EncounterWavesRule(TestQuestSourceCatalog.vanilla()))),
                    new EncounterMapper(), List.of("rescue.yml"));
        }

        @Bean
        QuestStatusPersistenceService questStatuses() {
            var service = mock(QuestStatusPersistenceService.class);
            when(service.prepareLoad(any()))
                    .thenReturn(CompletableFuture.completedFuture(() -> { }));
            return service;
        }

        @Bean
        QuestProgressPersistenceService questProgress() {
            var service = mock(QuestProgressPersistenceService.class);
            when(service.prepareLoad(any()))
                    .thenReturn(CompletableFuture.completedFuture(() -> { }));
            return service;
        }

        @Bean
        SkillPersistenceService skills() {
            var service = mock(SkillPersistenceService.class);
            when(service.prepareLoad(any()))
                    .thenReturn(CompletableFuture.completedFuture(() -> { }));
            return service;
        }

        @Bean
        CampaignPersistenceService campaigns() {
            var service = mock(CampaignPersistenceService.class);
            when(service.prepareLoad(any()))
                    .thenReturn(CompletableFuture.completedFuture(() -> { }));
            return service;
        }

        @Bean
        PlayerDiscoveryPersistenceService discoveries() {
            var service = mock(PlayerDiscoveryPersistenceService.class);
            when(service.prepareLoad(any()))
                    .thenReturn(CompletableFuture.completedFuture(() -> { }));
            return service;
        }

        @Bean
        AchievementPersistenceService achievements() {
            var service = mock(AchievementPersistenceService.class);
            when(service.prepareLoad(any()))
                    .thenReturn(CompletableFuture.completedFuture(() -> { }));
            return service;
        }
    }
}
