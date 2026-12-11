package io.github.kevinkowalczyk.adventara.encounters.application.service;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStartFeedback;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterSessionService;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterStatusUpdatedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.Encounter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterEnemy;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterWave;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.cache.EncounterCache;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.listener.EncounterOutcomeListener;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterDefinitionSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.ConcurrentTestActions;
import io.github.kevinkowalczyk.adventara.testsupport.TestEncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

public class EncounterSessionOutcomeTest {
    private final UUID player = UUID.randomUUID();
    private final EventBus events = new EventBus();
    private final PlayerLoadCoordinator playerLoads = new PlayerLoadCoordinator();
    private final PlayerDataCache dirty = new PlayerDataCache();
    private final EncounterCache cache = new EncounterCache(dirty);
    private final EncounterDefinitionSource registry = mock(EncounterDefinitionSource.class);
    private final TestEncounterEntitySpawner spawner = spy(new TestEncounterEntitySpawner());
    private final TestPlatformTaskScheduler scheduler = new TestPlatformTaskScheduler();
    private final EncounterOutcomeService lifecycle =
            new EncounterOutcomeService(cache, new GreenrobotDomainEventPublisher(events));
    private final EncounterOutcomeListener listener =
            new EncounterOutcomeListener(mock(DomainEventSubscriptions.class),
                    new GreenrobotDomainEventPublisher(events), lifecycle, playerLoads);
    private final EncounterSessionService encounters = new EncounterSessionService(
            registry, spawner, scheduler, new GreenrobotDomainEventPublisher(events), playerLoads,
            listener, mock(EncounterStartFeedback.class));
    private final PlatformTaskScheduler failingScheduler = mock(PlatformTaskScheduler.class);
    private final EncounterSessionService timeoutFailingService = new EncounterSessionService(
            registry, spawner, failingScheduler, new GreenrobotDomainEventPublisher(events),
            playerLoads, listener, mock(EncounterStartFeedback.class));
    private final Queue<EncounterFinishedEvent> results = new ConcurrentLinkedQueue<>();
    private final Queue<EncounterStatusUpdatedEvent> changes = new ConcurrentLinkedQueue<>();
    private PlayerLoadCoordinator.Session login;

    @BeforeEach
    void setUp() {
        events.register(listener);
        events.register(this);
        login = PlayerLogins.join(playerLoads, player);
        playerLoads.applyLoadedData(login, () -> cache.putAll(new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), EncounterStatus.INCOMPLETE))));
        when(registry.getAll()).thenReturn(Map.of(EncounterId.of("rescue"), definition(List.of(wave(0)))));
    }

    @AfterEach
    void tearDown() {
        events.unregister(listener);
        events.unregister(this);
    }

    @Nested
    class Completion {

        @Test
        void allWavesDefeatedPublishesCompletionOnceAndCancelsTimeout() {
            // Arrange
            when(registry.getAll()).thenReturn(Map.of(EncounterId.of("rescue"), definition(List.of(wave(0), wave(5)))));
            encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
            UUID sessionId = encounters.findSession(EncounterId.of("rescue")).orElseThrow().id();

            // Act
            defeatCurrentWave();
            scheduler.advanceTimeBy(Duration.ofSeconds(4));
            var waiting = cache.get(player, EncounterId.of("rescue"));
            scheduler.advanceTimeBy(Duration.ofSeconds(1));
            defeatCurrentWave();
            encounters.stop(sessionId).toCompletableFuture().join();
            scheduler.advanceTimeBy(Duration.ofSeconds(200));

            // Assert
            assertThat(waiting).contains(EncounterStatus.INCOMPLETE);
            assertThat(results).containsExactly(new EncounterFinishedEvent(
                    sessionId, player, EncounterId.of("rescue"), login.generation(), EncounterOutcome.COMPLETED));
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.COMPLETED);
            assertThat(changes).hasSize(1);
            assertThat(dirty.getDirtyVersion(player)).isEqualTo(1);
            assertThat(encounters.findSession(EncounterId.of("rescue"))).isEmpty();
        }
    }

    @Nested
    class Timeout {

        @Test
        void failsTheAttemptAtItsConfiguredDeadline() {
            // Arrange
            encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();

            // Act
            scheduler.advanceTimeBy(Duration.ofSeconds(179));
            var before = cache.get(player, EncounterId.of("rescue"));
            scheduler.advanceTimeBy(Duration.ofSeconds(1));

            // Assert
            assertThat(before).contains(EncounterStatus.INCOMPLETE);
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.FAILED);
            assertThat(results).hasSize(1);
            assertThat(spawner.spawnedEntities()).isEmpty();
        }

        @Test
        void schedulingFailureFailsTheCommittedAttemptAndReportsFailedStart() {
            // Arrange
            when(failingScheduler.scheduleAsync(any(), any()))
                    .thenThrow(new IllegalStateException("scheduler unavailable"));

            // Act
            var result = timeoutFailingService.start(player, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture().join();

            // Assert
            assertThat(result).isEqualTo(EncounterStartResult.FAILED);
            assertThat(results).extracting(EncounterFinishedEvent::outcome)
                    .containsExactly(EncounterOutcome.FAILED);
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.FAILED);
            assertThat(spawner.spawnedEntities()).isEmpty();
            assertThat(timeoutFailingService.findSession(EncounterId.of("rescue"))).isEmpty();
        }
    }

    @Nested
    class Stop {

        @ParameterizedTest
        @EnumSource(EncounterStatus.class)
        void explicitStopFailsStartedAttemptAndPreservesCompletedStatus(EncounterStatus status) {
            // Arrange
            cache.remove(player).statuses();
            cache.putAll(new PlayerEncounterStatuses(player, Map.of(EncounterId.of("rescue"), status)));
            encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
            UUID sessionId = encounters.findSession(EncounterId.of("rescue")).orElseThrow().id();

            // Act
            encounters.stop(sessionId).toCompletableFuture().join();
            encounters.stop(sessionId).toCompletableFuture().join();

            // Assert
            assertThat(results).extracting(EncounterFinishedEvent::outcome)
                    .containsExactly(EncounterOutcome.FAILED);
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(
                    status == EncounterStatus.COMPLETED
                            ? EncounterStatus.COMPLETED : EncounterStatus.FAILED);
            assertThat(changes).hasSize(status == EncounterStatus.INCOMPLETE ? 1 : 0);
            assertThat(spawner.spawnedEntities()).isEmpty();
        }

        @Test
        void cleanupFailurePublishesBeforeRemovalAndRetriesWithoutAnotherOutcome() {
            // Arrange
            encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
            UUID sessionId = encounters.findSession(EncounterId.of("rescue")).orElseThrow().id();
            doThrow(new IllegalStateException("remove failed")).when(spawner).remove(any());

            // Act
            var cleanup = encounters.stop(sessionId).toCompletableFuture();
            var committed = cache.get(player, EncounterId.of("rescue"));

            // Arrange
            doReturn(CompletableFuture.completedStage(null)).when(spawner).remove(any());

            // Act
            encounters.stopForPlayer(player, login.generation()).toCompletableFuture().join();

            // Assert
            assertThat(cleanup).isCompletedExceptionally();
            assertThat(committed).contains(EncounterStatus.FAILED);
            assertThat(results).hasSize(1);
            assertThat(changes).hasSize(1);
            assertThat(encounters.findSession(EncounterId.of("rescue"))).isEmpty();
        }
    }

    @Nested
    class Abort {

        @Test
        void cancelledPendingFirstSpawnDoesNotDelayOutcomeBarrierOrRecordFailure() {
            // Arrange
            CompletableFuture<UUID> spawn = new CompletableFuture<>();
            doReturn(spawn).when(spawner).spawn(any(), any(), any());
            var start = encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture();

            // Act
            var applied = encounters.stopForPlayer(player, login.generation()).toCompletableFuture();

            // Assert
            assertThat(applied).isCompleted();
            assertThat(start).isNotDone();
            assertThat(results).isEmpty();

            // Act
            spawn.complete(UUID.randomUUID());

            // Assert
            assertThat(start.join()).isEqualTo(EncounterStartResult.ABORTED);
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.INCOMPLETE);
        }

        @Test
        void simultaneousCompletionAndAbortCommitsExactlyOneTerminalResult() throws Exception {
            // Arrange
            encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
            var session = encounters.findSession(EncounterId.of("rescue")).orElseThrow();

            // Act
            ConcurrentTestActions.runConcurrently(
                    () -> encounters.enemyDefeated(session.entityIds().iterator().next()),
                    () -> encounters.stop(session.id()).toCompletableFuture().join());

            // Assert
            assertThat(results).hasSize(1);
            assertThat(changes).hasSize(1);
            assertThat(dirty.getDirtyVersion(player)).isEqualTo(1);
            EncounterOutcome outcome = results.element().outcome();
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(outcome == EncounterOutcome.COMPLETED
                    ? EncounterStatus.COMPLETED : EncounterStatus.FAILED);
        }
    }

    @Nested
    class Start {

        @Test
        void failedInitialWaveRollsBackWithoutAnOutcome() {
            // Arrange
            doThrow(new IllegalStateException("spawn failed")).when(spawner).spawn(any(), any(), any());

            // Act
            var result = encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();

            // Assert
            assertThat(result).isEqualTo(EncounterStartResult.FAILED);
            assertThat(results).isEmpty();
            assertThat(changes).isEmpty();
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.INCOMPLETE);
            assertThat(dirty.isDirty(player)).isFalse();
        }

        @Test
        void laterWaveSpawnFailureFailsTheStartedAttempt() {
            // Arrange
            when(registry.getAll()).thenReturn(Map.of(EncounterId.of("rescue"), definition(List.of(wave(0), wave(0)))));
            encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
            doThrow(new IllegalStateException("second wave failed"))
                    .when(spawner).spawn(any(), any(), any());

            // Act
            defeatCurrentWave();

            // Assert
            assertThat(results).extracting(EncounterFinishedEvent::outcome)
                    .containsExactly(EncounterOutcome.FAILED);
            assertThat(cache.get(player, EncounterId.of("rescue"))).contains(EncounterStatus.FAILED);
            assertThat(encounters.findSession(EncounterId.of("rescue"))).isEmpty();
        }

        @Test
        void missingLoadedLoginRejectsStartWithoutSpawning() {
            // Arrange
            PlayerLogins.join(playerLoads, player);

            // Act
            var result = encounters.start(player, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();

            // Assert
            assertThat(result).isEqualTo(EncounterStartResult.FAILED);
            assertThat(spawner.spawnedEntities()).isEmpty();
            assertThat(results).isEmpty();
        }
    }

    @Subscribe
    public void onFinished(EncounterFinishedEvent event) {
        results.add(event);
    }

    @Subscribe
    public void onChanged(EncounterStatusUpdatedEvent event) {
        changes.add(event);
    }

    /** Simulates platform death before reporting the tracked enemy to the coordinator. */
    private void defeatCurrentWave() {
        var session = encounters.findSession(EncounterId.of("rescue")).orElseThrow();
        session.entityIds().forEach(entity -> {
            spawner.remove(entity).toCompletableFuture().join();
            encounters.enemyDefeated(entity);
        });
    }

    private Encounter definition(List<EncounterWave> waves) {
        return new Encounter(EncounterId.of("rescue"),
                new EncounterSpawn("world", new EncounterCenter(10, 20), 8), waves, 180);
    }

    private EncounterWave wave(int delay) {
        return new EncounterWave(delay, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
    }
}
