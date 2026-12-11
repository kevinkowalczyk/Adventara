package io.github.kevinkowalczyk.adventara.encounters.e2e;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.playerdata.application.service.PlayerLoginService;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStartFeedback;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterOutcomeService;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterStatusQueryService;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.achievement.application.port.inbound.AchievementLoadCompletion;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache.persistence.AchievementPersistenceService;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUnlockUseCase;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.persistence.CampaignPersistenceService;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterSessionService;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterSessionService;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDao;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterStartRequestedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSessionState;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.persistence.EncounterPersistenceService;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.listener.EncounterOutcomeListener;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.listener.EncounterStartListener;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.loader.EncounterLoaderYamlImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.mapper.EncounterMapper;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser.EncounterParserYamlImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry.EncounterDefinitionRegistrar;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry.EncounterRegistry;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidatorImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterFieldsRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterSpawnRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterWavesRule;
import io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache.persistence.PlayerDiscoveryPersistenceService;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerLeftEvent;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataLoader;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataUnloader;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestSourceCatalog;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusInitializer;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTestConfig;
import io.github.kevinkowalczyk.adventara.testsupport.TestEncounterStartFeedback;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.testsupport.TestQuestSourceCatalog;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.SubscriberExceptionEvent;
import org.junit.jupiter.api.AfterEach;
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

/** Core E2E journeys through production event listeners, YAML loading and SQLite persistence. */
@ActiveProfiles("encounter-e2e-test")
@ContextConfiguration(classes = EncounterE2ETest.TestConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
public class EncounterE2ETest extends DatabaseIntegrationTest {
    private static final EncounterId ENCOUNTER = EncounterId.of("rescue");
    private final UUID player = UUID.randomUUID();
    @Autowired
    private PlayerLoginUseCase logins;

    @Autowired private EventBus events;
    @Autowired private EncounterSessionService encounters;
    @Autowired private EncounterCache cache;
    @Autowired private EncounterDao dao;
    @Autowired private EncounterDefinitionRegistrar registrar;
    @Autowired private PlayerLoadCoordinator loads;
    @Autowired private PlayerDataCache dirty;
    @Autowired private TestPlatformTaskScheduler scheduler;
    @Autowired private TestEncounterStartFeedback feedback;
    @Autowired private ControlledSpawner spawner;
    @Autowired private Path dataFolderPath;
    @Autowired private SubscriberFailures subscriberFailures;
    private final List<EncounterFinishedEvent> finished = new ArrayList<>();
    private final List<EncounterStatusUpdatedEvent> statusChanges = new ArrayList<>();

    @BeforeEach
    void registerDefinitionsAndObserver() {
        registrar.registerDefinitions();
        events.register(this);
    }

    @AfterEach
    void releaseTestResources() throws Exception {
        events.unregister(this);
        Files.deleteIfExists(dataFolderPath.resolve("encounters/rescue.yml"));
        Files.deleteIfExists(dataFolderPath.resolve("encounters"));
        Files.deleteIfExists(dataFolderPath);
        assertThat(subscriberFailures.failures).isEmpty();
    }

    @Test
    void delayedStartExclusiveOwnershipAndTimeout_ShouldFailOnlyOwnerAndCancelWork() {
        // Given two players connected through the production login flow.
        UUID contender = UUID.randomUUID();
        PlayerLogins.login(logins, player);
        PlayerLogins.login(logins, contender);
        assertThat(cache.get(player, ENCOUNTER)).contains(EncounterStatus.INCOMPLETE);
        assertThat(dsl.fetchCount(dsl.selectFrom("encounter_definitions"))).isEqualTo(1);
        assertThat(dirty.isDirty(player)).isFalse();

        // When the owner requests the YAML-defined encounter.
        events.post(new EncounterStartRequestedEvent(player, NpcId.of("farmer"), ENCOUNTER));
        // Then the configured delay and asynchronous spawning gate start feedback.
        EncounterSession reserved = encounters.findSession(ENCOUNTER).orElseThrow();
        assertThat(reserved.playerId()).isEqualTo(player);
        assertThat(feedback.messages()).isEmpty();
        scheduler.advanceTimeBy(Duration.ofSeconds(2).minusNanos(1));
        assertThat(spawner.requests).isEmpty();
        scheduler.advanceTimeBy(Duration.ofNanos(1));
        assertThat(spawner.requests).hasSize(1);
        assertThat(encounters.findSession(ENCOUNTER).orElseThrow().state())
                .isEqualTo(EncounterSessionState.STARTING);
        assertThat(feedback.messages()).isEmpty();
        spawner.completeSpawns();
        assertThat(spawner.requests).hasSize(2).allSatisfy(request -> {
            assertThat(request.session.id()).isEqualTo(reserved.id());
            assertThat(request.session.playerId()).isEqualTo(player);
            assertThat(request.session.npcId()).isEqualTo(NpcId.of("farmer"));
            assertThat(request.target).isEqualTo(EnemyKey.minecraft("zombie"));
            assertThat(request.spawn).isEqualTo(new EncounterSpawn("world",
                    new EncounterCenter(10, 20), 8));
        });
        assertThat(feedback.messages()).containsExactly(
                new TestEncounterStartFeedback.Message(player, EncounterStartResult.STARTED));
        EncounterSession running = encounters.findSession(ENCOUNTER).orElseThrow();
        assertThat(running.state()).isEqualTo(EncounterSessionState.RUNNING);
        assertThat(running.entityIds())
                .containsExactlyInAnyOrderElementsOf(spawner.entities.keySet());
        running.entityIds().forEach(entity -> assertThat(encounters.findSessionByEntity(entity))
                .contains(running));

        // When another loaded player requests the reserved encounter.
        events.post(new EncounterStartRequestedEvent(contender, NpcId.of("other-farmer"), ENCOUNTER));
        assertThat(feedback.messages()).containsExactly(
                new TestEncounterStartFeedback.Message(player, EncounterStartResult.STARTED),
                new TestEncounterStartFeedback.Message(
                        contender, EncounterStartResult.ALREADY_RUNNING));
        assertThat(encounters.findSession(ENCOUNTER)).contains(running);
        assertThat(cache.get(contender, ENCOUNTER)).contains(EncounterStatus.INCOMPLETE);
        assertThat(dirty.isDirty(contender)).isFalse();

        // Then only the owner fails, exactly at the running-session timeout.
        scheduler.advanceTimeBy(Duration.ofSeconds(5).minusNanos(1));
        assertThat(finished).isEmpty();
        assertThat(statusChanges).isEmpty();
        assertThat(encounters.findSession(ENCOUNTER)).contains(running);
        scheduler.advanceTimeBy(Duration.ofNanos(1));
        assertThat(finished).containsExactly(new EncounterFinishedEvent(running.id(), player,
                ENCOUNTER, loads.currentSession(player).orElseThrow().generation(),
                EncounterOutcome.FAILED));
        assertThat(statusChanges).containsExactly(new EncounterStatusUpdatedEvent(player,
                ENCOUNTER, EncounterStatus.INCOMPLETE, EncounterStatus.FAILED));
        assertThat(cache.get(player, ENCOUNTER)).contains(EncounterStatus.FAILED);
        assertThat(dirty.isDirty(player)).isTrue();
        assertThat(cache.get(contender, ENCOUNTER)).contains(EncounterStatus.INCOMPLETE);
        assertThat(dirty.isDirty(contender)).isFalse();
        assertThat(encounters.findSession(ENCOUNTER)).isEmpty();
        assertThat(spawner.entities).isEmpty();
        running.entityIds().forEach(entity ->
                assertThat(encounters.findSessionByEntity(entity)).isEmpty());
        scheduler.advanceTimeBy(Duration.ofMinutes(1));
        assertThat(spawner.requests).hasSize(2);
        assertThat(finished).hasSize(1);
        assertThat(statusChanges).hasSize(1);
    }

    @Test
    void leaveDuringPendingCleanup_ShouldPersistFailureBeforeRejoinAndReleaseOldReservation() {
        // Given a running attempt whose external entity cleanup will remain pending.
        PlayerLogins.login(logins, player);
        long oldGeneration = loads.currentSession(player).orElseThrow().generation();
        events.post(new EncounterStartRequestedEvent(player, NpcId.of("farmer"), ENCOUNTER));
        scheduler.advanceTimeBy(Duration.ofSeconds(2));
        spawner.completeSpawns();
        EncounterSession old = encounters.findSession(ENCOUNTER).orElseThrow();
        spawner.deferRemovals = true;

        // When the production leave listener saves the departing login.
        events.post(new PlayerLeftEvent(player));
        // Then SQL and cache unload complete before external cleanup.
        assertThat(spawner.removals).hasSize(2)
                .allSatisfy(removal -> assertThat(removal).isNotDone());
        assertThat(encounters.findSession(ENCOUNTER).orElseThrow().state())
                .isEqualTo(EncounterSessionState.STOPPING);
        assertThat(spawner.entities).hasSize(2);
        assertThat(dao.readPlayerEncounters(player).statuses()).containsExactlyEntriesOf(
                Map.of(ENCOUNTER, EncounterStatus.FAILED));
        assertThat(cache.getAll(player).statuses()).isEmpty();
        assertThat(loads.currentSession(player)).isEmpty();
        assertThat(dirty.isDirty(player)).isFalse();
        assertThat(finished).containsExactly(new EncounterFinishedEvent(old.id(), player,
                ENCOUNTER, oldGeneration, EncounterOutcome.FAILED));

        // When the player rejoins before old cleanup completes.
        PlayerLogins.login(logins, player);
        // Then the new login restores the failure and old cleanup releases its reservation.
        assertThat(loads.currentSession(player).orElseThrow().generation())
                .isGreaterThan(oldGeneration);
        assertThat(cache.get(player, ENCOUNTER)).contains(EncounterStatus.FAILED);
        assertThat(dirty.isDirty(player)).isFalse();
        assertThat(encounters.findSession(ENCOUNTER).orElseThrow().id()).isEqualTo(old.id());
        spawner.completeRemovals();
        assertThat(encounters.findSession(ENCOUNTER)).isEmpty();
        assertThat(spawner.entities).isEmpty();
        old.entityIds().forEach(entity ->
                assertThat(encounters.findSessionByEntity(entity)).isEmpty());

        // Start a new attempt late enough that the old timeout would precede its timeout.
        scheduler.advanceTimeBy(Duration.ofSeconds(1));
        events.post(new EncounterStartRequestedEvent(player, NpcId.of("farmer"), ENCOUNTER));
        scheduler.advanceTimeBy(Duration.ofSeconds(2));
        spawner.completeSpawns();
        EncounterSession replacement = encounters.findSession(ENCOUNTER).orElseThrow();
        assertThat(replacement.id()).isNotEqualTo(old.id());
        assertThat(replacement.state()).isEqualTo(EncounterSessionState.RUNNING);
        scheduler.advanceTimeBy(Duration.ofSeconds(2));
        assertThat(encounters.findSession(ENCOUNTER)).contains(replacement);
        assertThat(cache.get(player, ENCOUNTER)).contains(EncounterStatus.FAILED);
        assertThat(dirty.isDirty(player)).isFalse();
        assertThat(finished).hasSize(1);
        assertThat(statusChanges).containsExactly(new EncounterStatusUpdatedEvent(player,
                ENCOUNTER, EncounterStatus.INCOMPLETE, EncounterStatus.FAILED));
        spawner.deferRemovals = false;
        events.post(new PlayerLeftEvent(player));
        assertThat(encounters.findSession(ENCOUNTER)).isEmpty();
    }

    @Subscribe
    public void onFinished(EncounterFinishedEvent event) {
        finished.add(event);
    }

    @Subscribe
    public void onStatusUpdated(EncounterStatusUpdatedEvent event) {
        statusChanges.add(event);
    }

    /** Controls only the external entity boundary; production code owns every lifecycle callback. */
    public static class ControlledSpawner implements EncounterEntitySpawner {
        final List<SpawnRequest> requests = new ArrayList<>();
        final Map<UUID, EncounterSession> entities = new LinkedHashMap<>();
        final List<CompletableFuture<Void>> removals = new ArrayList<>();
        boolean deferRemovals;

        @Override
        public CompletionStage<UUID> spawn(
                EncounterSession session,
                EncounterSpawn spawn,
                EnemyKey target
        ) {
            CompletableFuture<UUID> completion = new CompletableFuture<>();
            requests.add(new SpawnRequest(session, spawn, target, completion));
            return completion;
        }

        void completeSpawns() {
            while (true) {
                var pending = requests.stream().filter(request -> !request.completion.isDone())
                        .findFirst();
                if (pending.isEmpty()) {
                    return;
                }
                SpawnRequest request = pending.orElseThrow();
                UUID entity = UUID.randomUUID();
                entities.put(entity, request.session);
                request.completion.complete(entity);
            }
        }

        @Override
        public CompletionStage<Void> remove(UUID entity) {
            CompletableFuture<Void> completion = new CompletableFuture<>();
            CompletionStage<Void> removed = completion.thenRun(() -> entities.remove(entity));
            removals.add(completion);
            if (!deferRemovals) {
                completion.complete(null);
            }
            return removed;
        }

        void completeRemovals() {
            removals.forEach(removal -> removal.complete(null));
        }

        record SpawnRequest(EncounterSession session, EncounterSpawn spawn,
                            EnemyKey target, CompletableFuture<UUID> completion) {}
    }

    public static class SubscriberFailures {
        final List<Throwable> failures = new ArrayList<>();

        @Subscribe
        public void onSubscriberException(SubscriberExceptionEvent event) {
            failures.add(event.throwable);
        }
    }

    @Profile("encounter-e2e-test")
    @Configuration(proxyBeanMethods = false)
    @Import({DatabaseIntegrationTestConfig.class, PlayerDataCache.class,
            PlayerLoadCoordinator.class, EncounterCache.class,
            EncounterDefinitionRegistrar.class, EncounterPersistenceService.class,
            EncounterOutcomeService.class, EncounterStatusQueryService.class,
            EncounterOutcomeListener.class, EncounterSessionService.class, EncounterStartListener.class,
            PlayerDataPersistenceService.class, PlayerDataLoader.class, PlayerDataUnloader.class,
            PlayerLoginService.class,
            EncounterLoaderYamlImpl.class, EncounterParserYamlImpl.class, EncounterValidatorImpl.class,
            EncounterFieldsRule.class, EncounterSpawnRule.class, EncounterWavesRule.class,
            EncounterMapper.class, EncounterRegistry.class})
    public static class TestConfig {
        @Bean
        QuestSourceCatalog questSourceCatalog() {
            return TestQuestSourceCatalog.vanilla();
        }

        @Bean
        SubscriberFailures subscriberFailures() {
            return new SubscriberFailures();
        }

        @Bean
        EventBus events(SubscriberFailures failures) {
            EventBus eventBus = new EventBus();
            eventBus.register(failures);
            return eventBus;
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
        ControlledSpawner spawner() {
            return new ControlledSpawner();
        }

        @Bean
        TestPlatformTaskScheduler scheduler() {
            return new TestPlatformTaskScheduler();
        }

        @Bean
        TestEncounterStartFeedback feedback() {
            return new TestEncounterStartFeedback();
        }

        @Bean
        DatabaseWorker databaseWorker() {
            return DatabaseWorkers.inline();
        }

        @Bean
        List<String> encounterResourceNames() {
            return List.of("rescue.yml");
        }

        @Bean
        Path dataFolderPath() throws Exception {
            Path folder = Files.createTempDirectory("encounter-e2e-");
            Files.createDirectories(folder.resolve("encounters"));
            Files.writeString(folder.resolve("encounters/rescue.yml"), """
                    id: rescue
                    spawn:
                      world: world
                      center:
                        x: 10
                        z: 20
                      radius: 8
                    waves:
                      - delay-seconds: 2
                        enemies:
                          - target: minecraft:zombie
                            amount: 2
                      - delay-seconds: 3
                        enemies:
                          - target: minecraft:skeleton
                            amount: 1
                    timeout-seconds: 5
                    """);
            return folder;
        }

        @Bean
        QuestStatusInitializer questStatusInitializer() {
            return mock(QuestStatusInitializer.class);
        }

        @Bean
        QuestUnlockUseCase questLifecycleService() {
            return mock(QuestUnlockUseCase.class);
        }

        @Bean
        CampaignStatusInitializer campaignStatusInitializer() {
            return mock(CampaignStatusInitializer.class);
        }

        @Bean
        CampaignUnlockUseCase campaignLifecycleService() {
            return mock(CampaignUnlockUseCase.class);
        }

        @Bean
        AchievementLoadCompletion achievementService() {
            return mock(AchievementLoadCompletion.class);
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
