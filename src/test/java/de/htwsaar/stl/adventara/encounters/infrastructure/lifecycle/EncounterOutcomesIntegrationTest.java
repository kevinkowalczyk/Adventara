package de.htwsaar.stl.adventara.encounters.infrastructure.lifecycle;

import de.htwsaar.stl.adventara.encounters.application.port.EncounterStartFeedback;
import de.htwsaar.stl.adventara.encounters.application.service.EncounterOutcomeService;
import de.htwsaar.stl.adventara.encounters.application.service.EncounterStatusQueryService;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.PluginShutdown;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.persistence.AchievementPersistenceService;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import de.htwsaar.stl.adventara.encounters.application.service.EncounterSessionService;
import de.htwsaar.stl.adventara.encounters.application.service.EncounterSessionService;
import de.htwsaar.stl.adventara.encounters.infrastructure.database.EncounterDao;
import de.htwsaar.stl.adventara.encounters.domain.events.EncounterFinishedEvent;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterStatus;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterOutcome;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.EncounterCacheImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceServiceImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.listener.EncounterOutcomeListener;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.mapper.EncounterMapper;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.parser.EncounterParserYamlImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.registry.EncounterDefinitionRegistrar;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.registry.EncounterRegistry;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.validator.EncounterValidatorImpl;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.validator.rules.EncounterFieldsRule;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.validator.rules.EncounterSpawnRule;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.validator.rules.EncounterWavesRule;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerLeftEvent;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerDataLoadResult;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerDataPersistenceServiceImpl;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerDataUnloader;
import de.htwsaar.stl.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import de.htwsaar.stl.adventara.testsupport.DatabaseIntegrationTest;
import de.htwsaar.stl.adventara.testsupport.DatabaseIntegrationTestConfig;
import de.htwsaar.stl.adventara.testsupport.TestEncounterEntitySpawner;
import de.htwsaar.stl.adventara.testsupport.TestPlatformTaskScheduler;
import de.htwsaar.stl.adventara.testsupport.TestQuestSourceCatalog;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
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
    @Autowired private EncounterCacheImpl cache;
    @Autowired private EncounterDao dao;
    @Autowired private EncounterDefinitionRegistrar registrar;
    @Autowired private EventBus events;
    @Autowired private TestEncounterEntitySpawner spawner;
    @Autowired private PluginShutdown shutdown;
    private CompletableFuture<Void> leave;
    private CompletableFuture<PlayerDataLoadResult> rejoin;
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
        persistence.load(player).join();
        var initial = cache.get(player, "rescue");
        encounters.start(player, "farmer", "rescue").toCompletableFuture().join();
        UUID entity = encounters.findSession("rescue").orElseThrow().entityIds().iterator().next();
        // Act
        encounters.enemyDefeated(entity);
        persistence.saveAndRemove(player).join();
        persistence.load(player).join();
        // Assert
        assertThat(initial).contains(EncounterStatus.INCOMPLETE);
        assertThat(cache.get(player, "rescue")).contains(EncounterStatus.COMPLETED);
        assertThat(dao.readPlayerEncounters(player))
                .containsEntry("rescue", EncounterStatus.COMPLETED);
    }

    @Test
    void domainPlayerLeft_ShouldPersistQueuedOutcomeBeforeCacheRemoval() {
        // Arrange
        persistence.load(player).join();
        encounters.start(player, "farmer", "rescue").toCompletableFuture().join();
        // Act
        events.post(new PlayerLeftEvent(player));
        // Assert
        assertThat(cache.getAll(player)).isEmpty();
        assertThat(dao.readPlayerEncounters(player))
                .containsEntry("rescue", EncounterStatus.FAILED);
        assertThat(spawner.spawnedEntities()).isEmpty();
    }

    @Test
    void rejoinWhileResultIsQueued_ShouldSaveOldOutcomeBeforeNewCachePublication() {
        // Arrange
        persistence.load(player).join();
        encounters.start(player, "farmer", "rescue").toCompletableFuture().join();
        // Act
        events.post("leave-and-rejoin");
        // Assert
        assertThat(deferredDuringDispatch).isTrue();
        assertThat(leave).isCompleted();
        assertThat(rejoin.join().applied()).isTrue();
        assertThat(cache.get(player, "rescue")).contains(EncounterStatus.FAILED);
        assertThat(dao.readPlayerEncounters(player))
                .containsEntry("rescue", EncounterStatus.FAILED);
    }

    @Test
    void lateOldSessionEvent_ShouldNotModifyTheReloadedPlayer() {
        // Arrange
        var old = persistence.load(player).join();
        encounters.start(player, "farmer", "rescue").toCompletableFuture().join();
        UUID oldSession = encounters.findSession("rescue").orElseThrow().id();
        persistence.saveAndRemove(player).join();
        persistence.load(player).join();
        // Act
        events.post(new EncounterFinishedEvent(oldSession, player, "rescue",
                old.generation(), EncounterOutcome.COMPLETED));
        // Assert
        assertThat(cache.get(player, "rescue")).contains(EncounterStatus.FAILED);
        assertThat(dao.readPlayerEncounters(player))
                .containsEntry("rescue", EncounterStatus.FAILED);
    }

    @Test
    void oldLeaveGeneration_ShouldNotStopANewAttempt() {
        // Arrange
        var old = persistence.load(player).join();
        persistence.saveAndRemove(player).join();
        persistence.load(player).join();
        encounters.start(player, "farmer", "rescue").toCompletableFuture().join();
        UUID currentSession = encounters.findSession("rescue").orElseThrow().id();
        // Act
        encounters.stopForPlayer(player, old.generation()).toCompletableFuture().join();
        // Assert
        assertThat(encounters.findSession("rescue")).get()
                .extracting(session -> session.id()).isEqualTo(currentSession);
        assertThat(cache.get(player, "rescue")).contains(EncounterStatus.INCOMPLETE);
    }

    @Test
    void shutdown_ShouldSaveFailureBeforeWaitingForEntityCleanup() {
        // Arrange
        persistence.load(player).join();
        encounters.start(player, "farmer", "rescue").toCompletableFuture().join();
        CompletableFuture<Void> removal = new CompletableFuture<>();
        doReturn(removal).when(spawner).remove(any());
        // Act
        shutdown.preDestroy();
        // Assert
        assertThat(removal).isNotDone();
        assertThat(dao.readPlayerEncounters(player))
                .containsEntry("rescue", EncounterStatus.FAILED);
        assertThat(cache.get(player, "rescue")).contains(EncounterStatus.FAILED);
        removal.complete(null);
        assertThat(encounters.findSession("rescue")).isEmpty();
    }

    @Subscribe
    public void onRejoin(String ignored) {
        leave = persistence.saveAndRemove(player);
        rejoin = persistence.load(player);
        deferredDuringDispatch = !leave.isDone() && !rejoin.isDone();
    }

    @Profile("encounter-outcomes-test")
    @Configuration(proxyBeanMethods = false)
    @Import({DatabaseIntegrationTestConfig.class, PlayerDataCacheImpl.class,
            PlayerLoadCoordinator.class, EncounterCacheImpl.class,
            EncounterDefinitionRegistrar.class, EncounterPersistenceServiceImpl.class,
            EncounterOutcomeService.class, EncounterStatusQueryService.class,
            EncounterOutcomeListener.class, EncounterSessionService.class,
            PlayerDataPersistenceServiceImpl.class, PlayerDataUnloader.class, PluginShutdown.class})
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

        @Bean(name = {"encounterExecutor", "playerDataExecutor"})
        Executor executor() {
            return Runnable::run;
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
