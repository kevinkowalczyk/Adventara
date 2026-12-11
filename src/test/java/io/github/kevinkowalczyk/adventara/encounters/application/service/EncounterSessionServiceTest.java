package io.github.kevinkowalczyk.adventara.encounters.application.service;

import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStartFeedback;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.encounters.application.service.EncounterSessionService;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterSessionLifecycleEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.exception.EncounterSpawnException;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.Encounter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterEnemy;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterWave;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSessionState;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterDefinitionSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.testsupport.EncounterTestSupport;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class EncounterSessionServiceTest {
    private final DomainEventPublisher eventPublisher = mock(DomainEventPublisher.class);
    private final EncounterDefinitionSource registry = mock(EncounterDefinitionSource.class);
    private final EncounterEntitySpawner spawner = mock(EncounterEntitySpawner.class);
    private final TestPlatformTaskScheduler scheduler = new TestPlatformTaskScheduler();
    private final EncounterSessionService service =
            new EncounterSessionService(registry, spawner, scheduler, eventPublisher, EncounterTestSupport.loadedPlayers(),
                    event -> CompletableFuture.completedStage(null), mock(EncounterStartFeedback.class));
    private final PlatformTaskScheduler failingScheduler = mock(PlatformTaskScheduler.class);
    private final EncounterSessionService delayedService =
            new EncounterSessionService(registry, spawner, failingScheduler, eventPublisher, EncounterTestSupport.loadedPlayers(),
                    event -> CompletableFuture.completedStage(null), mock(EncounterStartFeedback.class));
    private final UUID playerId = UUID.randomUUID();
    private final UUID firstEntityId = UUID.randomUUID();
    private final UUID secondEntityId = UUID.randomUUID();
    private final EncounterSpawn spawn =
            new EncounterSpawn("world", new EncounterCenter(10, 20), 8);

    @Nested
    class Shutdown {

        @Test
        void removesAnEnemyWhoseSpawnCompletesAfterShutdown() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 2)));
            CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
            when(spawner.spawn(any(), eq(spawn), any())).thenReturn(pendingSpawn);
            when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedStage(null));
            var started = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture();

            // Act
            service.shutdown();
            pendingSpawn.complete(firstEntityId);

            // Assert
            assertEquals(EncounterStartResult.ABORTED, started.join());
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
            verify(spawner).spawn(any(), eq(spawn), eq(EnemyKey.minecraft("zombie")));
            verify(spawner).remove(firstEntityId);
        }
    }

    @Nested
    class FindSessionsForPlayer {

        @Test
        void excludesAnotherPlayersRunningEncounter() {
            // Arrange
            UUID otherPlayer = UUID.randomUUID();
            var first = new Encounter(EncounterId.of("rescue"), spawn,
                    List.of(new EncounterWave(0,
                            List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)))), 180);
            var second = new Encounter(EncounterId.of("defend"), spawn, first.waves(), 180);
            when(registry.getAll()).thenReturn(Map.of(EncounterId.of("rescue"), first, EncounterId.of("defend"), second));
            when(spawner.spawn(any(), any(), any())).thenReturn(
                    CompletableFuture.completedStage(firstEntityId),
                    CompletableFuture.completedStage(secondEntityId));
            service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
            service.start(otherPlayer, NpcId.of("guard"), EncounterId.of("defend")).toCompletableFuture().join();

            // Act
            var forPlayer = service.findSessionsForPlayer(playerId);
            var forOtherPlayer = service.findSessionsForPlayer(otherPlayer);

            // Assert
            assertEquals(List.of(service.findSession(EncounterId.of("rescue")).orElseThrow()), forPlayer);
            assertEquals(List.of(service.findSession(EncounterId.of("defend")).orElseThrow()), forOtherPlayer);
            assertTrue(service.findSessionsForPlayer(UUID.randomUUID()).isEmpty());
        }
    }

    @Nested
    class Start {

        @Test
        void rejectsUnknownEncounterWithoutSpawning() {
            // Arrange
            when(registry.getAll()).thenReturn(Map.of());

            // Act
            EncounterStartResult result = service.start(playerId, NpcId.of("farmer"), EncounterId.of("unknown"))
                    .toCompletableFuture().join();

            // Assert
            assertEquals(EncounterStartResult.UNKNOWN_ENCOUNTER, result);
            verifyNoInteractions(spawner, eventPublisher);
            assertTrue(service.findSession(EncounterId.of("unknown")).isEmpty());
        }

        @Test
        void spawnsExactInitialWaveAndAssignsSession() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 2),
                    new EncounterEnemy(EnemyKey.minecraft("skeleton"), 1)));
            UUID archerId = UUID.randomUUID();
            when(spawner.spawn(any(), eq(spawn), any())).thenReturn(
                    CompletableFuture.completedFuture(firstEntityId),
                    CompletableFuture.completedFuture(secondEntityId),
                    CompletableFuture.completedFuture(archerId));

            // Act
            EncounterStartResult result = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture().join();

            // Assert
            assertEquals(EncounterStartResult.STARTED, result);
            var order = inOrder(spawner);
            order.verify(spawner, times(2)).spawn(any(), eq(spawn), eq(EnemyKey.minecraft("zombie")));
            order.verify(spawner).spawn(any(), eq(spawn), eq(EnemyKey.minecraft("skeleton")));
            order.verifyNoMoreInteractions();
            EncounterSession session = service.findSession(EncounterId.of("rescue")).orElseThrow();
            assertEquals(playerId, session.playerId());
            assertEquals(NpcId.of("farmer"), session.npcId());
            assertEquals(EncounterId.of("rescue"), session.encounterId());
            assertEquals(EncounterSessionState.RUNNING, session.state());
            assertEquals(Set.of(firstEntityId, secondEntityId, archerId), session.entityIds());
            assertEquals(session, service.findSessionByEntity(firstEntityId).orElseThrow());
            ArgumentCaptor<EncounterSession> snapshots =
                    ArgumentCaptor.forClass(EncounterSession.class);
            verify(spawner, times(3)).spawn(snapshots.capture(), eq(spawn), any());
            assertTrue(snapshots.getAllValues().stream()
                    .allMatch(value -> value.id().equals(session.id())));
            assertTrue(snapshots.getAllValues().getFirst().entityIds().isEmpty());
            assertThrows(UnsupportedOperationException.class, () -> session.entityIds().clear());
        }

        @Test
        void waitsForInitialDelayAndSpawnCompletion() {
            // Arrange
            registerEncounter(5, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
            when(spawner.spawn(any(), any(), any())).thenReturn(pendingSpawn);

            // Act
            CompletableFuture<EncounterStartResult> result = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture();
            scheduler.advanceTimeBy(Duration.ofSeconds(4));

            // Assert
            assertFalse(result.isDone());
            verifyNoInteractions(spawner);
            assertEquals(EncounterSessionState.STARTING,
                    service.findSession(EncounterId.of("rescue")).orElseThrow().state());

            // Act
            scheduler.advanceTimeBy(Duration.ofSeconds(1));

            // Assert
            assertFalse(result.isDone());

            // Act
            pendingSpawn.complete(firstEntityId);

            // Assert
            assertEquals(EncounterStartResult.STARTED, result.join());
        }

        @Test
        void cancelsDelayHandleInstalledAfterTheAttemptWasStopped() {
            // Arrange
            registerEncounter(5, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            TaskHandle handle = mock(TaskHandle.class);
            when(failingScheduler.scheduleAsync(any(), any())).thenAnswer(invocation -> {
                UUID sessionId = delayedService.findSession(EncounterId.of("rescue")).orElseThrow().id();
                delayedService.stop(sessionId);
                return handle;
            });

            // Act
            var started = delayedService.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture();

            // Assert
            assertEquals(EncounterStartResult.ABORTED, started.join());
            verify(handle).cancel();
            verifyNoInteractions(spawner);
            assertTrue(delayedService.findSession(EncounterId.of("rescue")).isEmpty());
        }

        @Test
        void cancelsTimeoutHandleInstalledAfterTheAttemptWasStopped() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            TaskHandle handle = mock(TaskHandle.class);
            when(spawner.spawn(any(), any(), any()))
                    .thenReturn(CompletableFuture.completedStage(firstEntityId));
            when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedStage(null));
            when(failingScheduler.scheduleAsync(any(), any())).thenAnswer(invocation -> {
                UUID sessionId = delayedService.findSession(EncounterId.of("rescue")).orElseThrow().id();
                delayedService.stop(sessionId);
                return handle;
            });

            // Act
            delayedService.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();

            // Assert
            verify(handle).cancel();
            verify(spawner).remove(firstEntityId);
            assertTrue(delayedService.findSession(EncounterId.of("rescue")).isEmpty());
            assertTrue(delayedService.findSessionByEntity(firstEntityId).isEmpty());
        }

        @Test
        void reservesEncounterAcrossConcurrentPlayers() throws Exception {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
            when(spawner.spawn(any(), any(), any())).thenReturn(pendingSpawn);
            CountDownLatch startTogether = new CountDownLatch(1);

            // Act
            try (var executor = Executors.newFixedThreadPool(2)) {
                var first = executor.submit(() -> {
                    startTogether.await();
                    return service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"));
                });
                var second = executor.submit(() -> {
                    startTogether.await();
                    return service.start(UUID.randomUUID(), NpcId.of("farmer"), EncounterId.of("rescue"));
                });
                startTogether.countDown();
                CompletionStage<EncounterStartResult> firstResult = first.get();
                CompletionStage<EncounterStartResult> secondResult = second.get();
                pendingSpawn.complete(firstEntityId);

                // Assert
                assertEquals(Set.of(EncounterStartResult.STARTED, EncounterStartResult.ALREADY_RUNNING),
                        Set.of(firstResult.toCompletableFuture().join(),
                                secondResult.toCompletableFuture().join()));
                verify(spawner).spawn(any(), any(), any());
            }
        }

        @Test
        void rollsBackOnAsynchronousSpawnFailureAndAllowsRetry() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 2)));
            when(spawner.spawn(any(), any(), any())).thenReturn(
                    CompletableFuture.completedFuture(firstEntityId),
                    CompletableFuture.failedFuture(new IllegalStateException("chunk unavailable")));
            when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));

            // Act
            EncounterStartResult result = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture().join();

            // Assert
            assertEquals(EncounterStartResult.FAILED, result);
            verify(spawner).remove(firstEntityId);
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
            assertTrue(service.findSessionByEntity(firstEntityId).isEmpty());

            // Arrange
            when(spawner.spawn(any(), any(), any())).thenAnswer(
                    ignored -> CompletableFuture.completedFuture(UUID.randomUUID()));

            // Act
            EncounterStartResult retried = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture().join();

            // Assert
            assertEquals(EncounterStartResult.STARTED, retried);
        }

        @Test
        void releasesReservationOnSynchronousSpawnFailure() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            when(spawner.spawn(any(), any(), any()))
                    .thenThrow(new IllegalStateException("spawn failed"));

            // Act
            EncounterStartResult result = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture().join();

            // Assert
            assertEquals(EncounterStartResult.FAILED, result);
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
            verify(spawner, never()).remove(any());
        }

        @Test
        void retainsReservationWhenRollbackFails() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 2)));
            when(spawner.spawn(any(), any(), any())).thenReturn(
                    CompletableFuture.completedFuture(firstEntityId),
                    CompletableFuture.failedFuture(new IllegalStateException("spawn failed")));
            when(spawner.remove(firstEntityId)).thenReturn(
                    CompletableFuture.failedFuture(new IllegalStateException("remove failed")));

            // Act
            CompletableFuture<EncounterStartResult> start = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture();

            // Assert
            assertThrows(CompletionException.class, start::join);
            EncounterSession session = service.findSession(EncounterId.of("rescue")).orElseThrow();
            assertEquals(EncounterSessionState.STOPPING, session.state());
            assertEquals(Set.of(firstEntityId), session.entityIds());

            // Arrange
            when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));

            // Act
            boolean stopped = service.stop(session.id()).toCompletableFuture().join();

            // Assert
            assertTrue(stopped);
        }

        @Test
        void continuesWhenCallerCancelsReturnedFuture() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
            when(spawner.spawn(any(), any(), any())).thenReturn(pendingSpawn);

            // Act
            CompletableFuture<EncounterStartResult> start = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture();
            start.cancel(false);
            pendingSpawn.complete(firstEntityId);

            // Assert
            assertEquals(EncounterSessionState.RUNNING,
                    service.findSession(EncounterId.of("rescue")).orElseThrow().state());
            assertTrue(service.findSessionByEntity(firstEntityId).isPresent());
        }

        @Test
        void releasesReservationWhenDelaySchedulingFails() {
            // Arrange
            registerEncounter(5, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            when(failingScheduler.scheduleAsync(any(), any()))
                    .thenThrow(new IllegalStateException("shutdown"));

            // Act
            EncounterStartResult result = delayedService.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture().join();

            // Assert
            assertEquals(EncounterStartResult.FAILED, result);
            assertTrue(delayedService.findSession(EncounterId.of("rescue")).isEmpty());
            verifyNoInteractions(spawner);
        }

        @Test
        void keepsDifferentEncounterSessionsIndependent() {
            // Arrange
            Encounter first = new Encounter(EncounterId.of("rescue"), spawn,
                    List.of(new EncounterWave(0,
                            List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)))),
                    180);
            Encounter second = new Encounter(EncounterId.of("ambush"), spawn, first.waves(), 180);
            when(registry.getAll()).thenReturn(Map.of(first.id(), first, second.id(), second));
            when(spawner.spawn(any(), any(), any())).thenReturn(
                    CompletableFuture.completedFuture(firstEntityId),
                    CompletableFuture.completedFuture(secondEntityId));
            when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));

            // Act
            service.start(playerId, NpcId.of("farmer"), first.id()).toCompletableFuture().join();
            service.start(playerId, NpcId.of("guard"), second.id()).toCompletableFuture().join();
            EncounterSession firstSession = service.findSession(first.id()).orElseThrow();
            EncounterSession secondSession = service.findSession(second.id()).orElseThrow();
            service.stop(firstSession.id()).toCompletableFuture().join();

            // Assert
            assertTrue(service.findSession(first.id()).isEmpty());
            assertEquals(secondSession, service.findSessionByEntity(secondEntityId).orElseThrow());
            assertEquals(Set.of(firstEntityId), firstSession.entityIds());
            verify(spawner, never()).remove(secondEntityId);
        }

        @Test
        void rejectsMissingIdentifiersBeforeReservingSession() {
            // Arrange
            String blankId = " ";

            // Act & Assert
            assertThrows(NullPointerException.class, () -> service.start(null, NpcId.of("farmer"), EncounterId.of("rescue")));
            assertThrows(NullPointerException.class, () -> service.start(playerId, null, EncounterId.of("rescue")));
            assertThrows(NullPointerException.class, () -> service.start(playerId, NpcId.of("farmer"), null));
            assertThrows(IllegalArgumentException.class, () -> NpcId.of(blankId));
            assertThrows(IllegalArgumentException.class, () -> EncounterId.of(blankId));

            // Assert
            verifyNoInteractions(registry, spawner);
        }

        @Test
        void tracksPartialSpawnWhenAdapterRollbackFails() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            when(spawner.spawn(any(), any(), any())).thenReturn(CompletableFuture.failedFuture(
                    new EncounterSpawnException(firstEntityId,
                            new IllegalStateException("partial spawn"))));
            when(spawner.remove(firstEntityId)).thenReturn(
                    CompletableFuture.failedFuture(new IllegalStateException("remove failed")));

            // Act
            CompletableFuture<EncounterStartResult> start = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture();

            // Assert
            assertThrows(CompletionException.class, start::join);
            EncounterSession retained = service.findSession(EncounterId.of("rescue")).orElseThrow();
            assertEquals(Set.of(firstEntityId), retained.entityIds());
            assertEquals(retained, service.findSessionByEntity(firstEntityId).orElseThrow());
            assertEquals(EncounterSessionState.STOPPING, retained.state());

            // Arrange
            when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));

            // Act
            boolean stopped = service.stop(retained.id()).toCompletableFuture().join();

            // Assert
            assertTrue(stopped);
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
        }

        @Test
        void cleansSynchronousPartialSpawnFailureBeforeReleasingSession() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            when(spawner.spawn(any(), any(), any())).thenThrow(
                    new EncounterSpawnException(firstEntityId,
                            new IllegalStateException("partial spawn")));
            when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));

            // Act
            EncounterStartResult result = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture().join();

            // Assert
            assertEquals(EncounterStartResult.FAILED, result);
            verify(spawner).remove(firstEntityId);
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
            assertTrue(service.findSessionByEntity(firstEntityId).isEmpty());
        }
    }

    @Nested
    class Stop {

        @Test
        void cancelsScheduledDelayAndTimeoutHandles() {
            // Arrange
            var delayHandle = mock(TaskHandle.class);
            var timeoutHandle = mock(TaskHandle.class);
            var delayedCallback = ArgumentCaptor.forClass(Runnable.class);
            when(failingScheduler.scheduleAsync(any(), delayedCallback.capture()))
                    .thenReturn(delayHandle, timeoutHandle);
            registerEncounter(5, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            when(spawner.spawn(any(), any(), any()))
                    .thenReturn(CompletableFuture.completedStage(firstEntityId));
            when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedStage(null));
            var start = delayedService.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture();
            delayedCallback.getValue().run();
            assertEquals(EncounterStartResult.STARTED, start.join());
            var session = delayedService.findSession(EncounterId.of("rescue")).orElseThrow();

            // Act
            boolean stopped = delayedService.stop(session.id()).toCompletableFuture().join();

            // Assert
            assertTrue(stopped);
            verify(delayHandle).cancel();
            verify(timeoutHandle).cancel();
            assertTrue(delayedService.findSession(EncounterId.of("rescue")).isEmpty());
            assertTrue(delayedService.findSessionByEntity(firstEntityId).isEmpty());
        }

        @Test
        void waitsForPendingSpawnAndRemovesLateEntityWithoutSpawningNextEnemy() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 2)));
            CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
            when(spawner.spawn(any(), any(), any())).thenReturn(pendingSpawn);
            when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));
            CompletionStage<EncounterStartResult> start = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"));
            UUID sessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();

            // Act
            CompletableFuture<Boolean> stop = service.stop(sessionId).toCompletableFuture();

            // Assert
            assertFalse(stop.isDone());
            assertEquals(EncounterSessionState.STOPPING,
                    service.findSession(EncounterId.of("rescue")).orElseThrow().state());

            // Act
            pendingSpawn.complete(firstEntityId);

            // Assert
            assertTrue(stop.join());
            assertEquals(EncounterStartResult.ABORTED, start.toCompletableFuture().join());
            verify(spawner).spawn(any(), any(), any());
            verify(spawner).remove(firstEntityId);
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
        }

        @Test
        void cancelsPendingDelayAndSettlesStartWithoutSpawning() {
            // Arrange
            registerEncounter(5, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            CompletionStage<EncounterStartResult> start = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"));
            UUID sessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();

            // Act
            boolean stopped = service.stop(sessionId).toCompletableFuture().join();
            scheduler.advanceTimeBy(Duration.ofSeconds(10));

            // Assert
            assertTrue(stopped);
            assertEquals(EncounterStartResult.ABORTED, start.toCompletableFuture().join());
            verifyNoInteractions(spawner);
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
        }

        @Test
        void sharesCleanupAndKeepsReservationUntilRemovalCompletes() {
            // Arrange
            startSingleEnemy();
            UUID sessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();
            CompletableFuture<Void> pendingRemoval = new CompletableFuture<>();
            when(spawner.remove(firstEntityId)).thenReturn(pendingRemoval);

            // Act
            CompletableFuture<Boolean> first = service.stop(sessionId).toCompletableFuture();
            CompletableFuture<Boolean> second = service.stop(sessionId).toCompletableFuture();

            // Assert
            assertFalse(first.isDone());
            assertFalse(second.isDone());
            assertEquals(EncounterStartResult.ALREADY_RUNNING,
                    service.start(UUID.randomUUID(), NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join());
            verify(spawner).remove(firstEntityId);

            // Act
            pendingRemoval.complete(null);

            // Assert
            assertTrue(first.join());
            assertTrue(second.join());
            assertTrue(service.findSessionByEntity(firstEntityId).isEmpty());
            assertFalse(service.stop(sessionId).toCompletableFuture().join());
        }

        @Test
        void retainsFailedEntitiesAndRetriesOnlyFailedRemovals() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 2)));
            when(spawner.spawn(any(), any(), any())).thenReturn(
                    CompletableFuture.completedFuture(firstEntityId),
                    CompletableFuture.completedFuture(secondEntityId));
            service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
            UUID sessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();
            var removalFailure = new IllegalStateException("remove failed");
            when(spawner.remove(firstEntityId)).thenThrow(removalFailure);
            when(spawner.remove(secondEntityId)).thenReturn(CompletableFuture.completedFuture(null));

            // Act
            CompletableFuture<Boolean> stop = service.stop(sessionId).toCompletableFuture();

            // Assert
            assertEquals(removalFailure, assertThrows(CompletionException.class, stop::join).getCause());
            assertEquals(Set.of(firstEntityId),
                    service.findSession(EncounterId.of("rescue")).orElseThrow().entityIds());
            assertTrue(service.findSessionByEntity(firstEntityId).isPresent());
            assertTrue(service.findSessionByEntity(secondEntityId).isEmpty());

            // Act
            EncounterStartResult reentry = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture().join();

            // Assert
            assertEquals(EncounterStartResult.ALREADY_RUNNING, reentry);

            // Arrange
            doReturn(CompletableFuture.completedFuture(null)).when(spawner).remove(firstEntityId);

            // Act
            boolean stopped = service.stop(sessionId).toCompletableFuture().join();

            // Assert
            assertTrue(stopped);
            verify(spawner, times(2)).remove(firstEntityId);
            verify(spawner).remove(secondEntityId);
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
        }

        @Test
        void continuesCleanupWhenCallerCancelsReturnedFuture() {
            // Arrange
            startSingleEnemy();
            UUID sessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();
            CompletableFuture<Void> pendingRemoval = new CompletableFuture<>();
            when(spawner.remove(firstEntityId)).thenReturn(pendingRemoval);

            // Act
            service.stop(sessionId).toCompletableFuture().cancel(false);
            pendingRemoval.complete(null);

            // Assert
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
            assertTrue(service.findSessionByEntity(firstEntityId).isEmpty());
        }

        @Test
        void doesNotStopReplacementSessionUsingOldSessionId() {
            // Arrange
            startSingleEnemy();
            UUID oldSessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();
            when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));
            service.stop(oldSessionId).toCompletableFuture().join();
            when(spawner.spawn(any(), any(), any())).thenReturn(
                    CompletableFuture.completedFuture(secondEntityId));
            service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();

            // Act
            boolean stopped = service.stop(oldSessionId).toCompletableFuture().join();

            // Assert
            assertFalse(stopped);
            assertEquals(Set.of(secondEntityId),
                    service.findSession(EncounterId.of("rescue")).orElseThrow().entityIds());
            verify(spawner, never()).remove(secondEntityId);
        }

        @Test
        void doesNotAutomaticallyRetryFailedCleanupWhileStartIsPending() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 2)));
            CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
            when(spawner.spawn(any(), any(), any())).thenReturn(pendingSpawn);
            when(spawner.remove(firstEntityId)).thenReturn(
                    CompletableFuture.failedFuture(new IllegalStateException("remove failed")));
            CompletionStage<EncounterStartResult> start = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"));
            UUID sessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();

            // Act
            CompletableFuture<Boolean> stop = service.stop(sessionId).toCompletableFuture();
            pendingSpawn.complete(firstEntityId);

            // Assert
            assertThrows(CompletionException.class, stop::join);
            assertThrows(CompletionException.class, () -> start.toCompletableFuture().join());
            verify(spawner).remove(firstEntityId);
            assertEquals(Set.of(firstEntityId),
                    service.findSession(EncounterId.of("rescue")).orElseThrow().entityIds());
        }

        @Test
        void finishesCleanupEvenWhenTaskCancellationThrows() {
            // Arrange
            registerEncounter(5, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            TaskHandle handle = mock(TaskHandle.class);
            ArgumentCaptor<Runnable> delayedTask = ArgumentCaptor.forClass(Runnable.class);
            when(failingScheduler.scheduleAsync(any(), delayedTask.capture())).thenReturn(handle);
            doThrow(new IllegalStateException("scheduler shutdown")).when(handle).cancel();
            CompletionStage<EncounterStartResult> start = delayedService.start(playerId, NpcId.of("farmer"),
                    EncounterId.of("rescue"));
            UUID sessionId = delayedService.findSession(EncounterId.of("rescue")).orElseThrow().id();

            // Act
            boolean stopped = delayedService.stop(sessionId).toCompletableFuture().join();
            delayedTask.getValue().run();

            // Assert
            assertTrue(stopped);
            assertEquals(EncounterStartResult.ABORTED, start.toCompletableFuture().join());
            assertTrue(delayedService.findSession(EncounterId.of("rescue")).isEmpty());
            verifyNoInteractions(spawner);
        }

        @Test
        void waitsForEveryRemovalEvenIfAnotherRemovalFails() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 2)));
            when(spawner.spawn(any(), any(), any())).thenReturn(
                    CompletableFuture.completedFuture(firstEntityId),
                    CompletableFuture.completedFuture(secondEntityId));
            service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
            UUID sessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();
            CompletableFuture<Void> pendingRemoval = new CompletableFuture<>();
            when(spawner.remove(firstEntityId)).thenReturn(
                    CompletableFuture.failedFuture(new IllegalStateException("remove failed")));
            when(spawner.remove(secondEntityId)).thenReturn(pendingRemoval);

            // Act
            CompletableFuture<Boolean> stop = service.stop(sessionId).toCompletableFuture();

            // Assert
            assertFalse(stop.isDone());

            // Act
            pendingRemoval.complete(null);

            // Assert
            assertThrows(CompletionException.class, stop::join);
            assertEquals(Set.of(firstEntityId),
                    service.findSession(EncounterId.of("rescue")).orElseThrow().entityIds());
            verify(spawner).remove(firstEntityId);
            verify(spawner).remove(secondEntityId);
        }

        @Test
        void ignoresUnknownSessionWithoutPlatformCalls() {
            // Arrange
            UUID unknownSessionId = UUID.randomUUID();

            // Act
            boolean stopped = service.stop(unknownSessionId).toCompletableFuture().join();

            // Assert
            assertFalse(stopped);
            assertTrue(service.findSessionByEntity(firstEntityId).isEmpty());
            verifyNoInteractions(spawner, registry);
        }

        @Test
        void sharesFailedCleanupWhenSpawnCompletesConcurrently() throws Exception {
            // Arrange
            when(spawner.remove(any())).thenReturn(
                    CompletableFuture.failedFuture(new IllegalStateException("remove failed")));

            try (var executor = Executors.newFixedThreadPool(2)) {
                for (int iteration = 0; iteration < 50; iteration++) {
                    EncounterId encounterId = EncounterId.of("rescue_" + iteration);
                    Encounter encounter = new Encounter(encounterId, spawn,
                            List.of(new EncounterWave(0,
                                    List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)))), 180);
                    when(registry.getAll()).thenReturn(Map.of(encounterId, encounter));
                    CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
                    when(spawner.spawn(any(), any(), any())).thenReturn(pendingSpawn);
                    UUID entityId = UUID.randomUUID();
                    CompletionStage<EncounterStartResult> start = service.start(
                            playerId, NpcId.of("farmer"), encounterId);
                    UUID sessionId = service.findSession(encounterId).orElseThrow().id();
                    CountDownLatch runTogether = new CountDownLatch(1);

                    // Act
                    var stop = executor.submit(() -> {
                        runTogether.await();
                        return service.stop(sessionId);
                    });
                    var spawnCompletion = executor.submit(() -> {
                        runTogether.await();
                        return pendingSpawn.complete(entityId);
                    });
                    runTogether.countDown();
                    CompletableFuture<Boolean> stopped = stop.get(10, TimeUnit.SECONDS)
                            .toCompletableFuture();
                    spawnCompletion.get(10, TimeUnit.SECONDS);

                    // Assert
                    assertThrows(CompletionException.class, stopped::join);
                    start.handle((result, failure) -> {
                        assertTrue(result == EncounterStartResult.STARTED || failure != null);
                        return null;
                    }).toCompletableFuture().join();
                    assertEquals(Set.of(entityId),
                            service.findSession(encounterId).orElseThrow().entityIds());
                    verify(spawner).remove(entityId);
                }
            }
        }

        @Test
        void cancelsWaitingWaveWithoutCreatingFurtherEnemies() {
            // Arrange
            startSingleEnemy();
            UUID sessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();
            service.enemyDefeated(firstEntityId);

            // Act
            boolean stopped = service.stop(sessionId).toCompletableFuture().join();
            scheduler.advanceTimeBy(Duration.ofSeconds(10));

            // Assert
            assertTrue(stopped);
            verify(spawner).spawn(any(), any(), any());
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
            verify(spawner, never()).remove(any());
        }

        @Test
        void waitsForPendingSpawnInLaterWaveAndRemovesLateEnemy() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
            when(spawner.spawn(any(), any(), any())).thenReturn(
                    CompletableFuture.completedFuture(firstEntityId), pendingSpawn);
            when(spawner.remove(secondEntityId)).thenReturn(CompletableFuture.completedFuture(null));
            service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
            UUID sessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();
            service.enemyDefeated(firstEntityId);
            scheduler.advanceTimeBy(Duration.ofSeconds(5));

            // Act
            CompletableFuture<Boolean> stop = service.stop(sessionId).toCompletableFuture();

            // Assert
            assertFalse(stop.isDone());

            // Act
            pendingSpawn.complete(secondEntityId);

            // Assert
            assertTrue(stop.join());
            verify(spawner).spawn(any(), any(), eq(EnemyKey.minecraft("skeleton")));
            verify(spawner).remove(secondEntityId);
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
            assertTrue(service.findSessionByEntity(secondEntityId).isEmpty());
        }
    }

    @Nested
    class EnemyDefeated {

        @Test
        void advancesAfterTheWaveCommitsWhenDefeatedBeforeSpawnSettles() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            // Death can arrive after entity ownership is tracked but before the spawn stage settles.
            var spawning = new CompletableFuture<UUID>() {
                @Override
                public <U> CompletableFuture<U> handle(
                        BiFunction<? super UUID, Throwable, ? extends U> action) {
                    return super.handle(action).thenApply(result -> {
                        service.enemyDefeated(firstEntityId);
                        return result;
                    });
                }
            };
            when(spawner.spawn(any(), any(), any())).thenReturn(spawning);
            var started = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture();

            // Act
            spawning.complete(firstEntityId);

            // Assert
            assertEquals(EncounterStartResult.STARTED, started.join());
            assertTrue(service.findSessionByEntity(firstEntityId).isEmpty());
            var nextWave = service.findSession(EncounterId.of("rescue")).orElseThrow();
            assertEquals(EncounterSessionState.WAITING, nextWave.state());
            assertEquals(2, nextWave.wave().number());
            assertTrue(nextWave.entityIds().isEmpty());
        }

        @Test
        void waitsForWholeWaveThenHonorsNextWaveDelay() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 2)));
            when(spawner.spawn(any(), any(), any())).thenAnswer(
                    ignored -> CompletableFuture.completedFuture(UUID.randomUUID()));
            service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
            EncounterSession first = service.findSession(EncounterId.of("rescue")).orElseThrow();
            List<UUID> enemies = List.copyOf(first.entityIds());

            // Act
            service.enemyDefeated(enemies.getFirst());

            // Assert
            assertEquals(1, service.findSession(EncounterId.of("rescue")).orElseThrow().entityIds().size());
            assertEquals(EncounterSessionState.RUNNING,
                    service.findSession(EncounterId.of("rescue")).orElseThrow().state());

            // Act
            service.enemyDefeated(enemies.getLast());
            EncounterSession waiting = service.findSession(EncounterId.of("rescue")).orElseThrow();

            // Assert
            assertEquals(EncounterSessionState.WAITING, waiting.state());
            assertEquals(2, waiting.wave().number());
            assertEquals(4, waiting.wave().totalEnemies());
            assertEquals(first.id(), waiting.id());
            assertTrue(waiting.entityIds().isEmpty());

            // Act
            scheduler.advanceTimeBy(Duration.ofSeconds(4));

            // Assert
            verify(spawner, times(2)).spawn(any(), any(), any());

            // Act
            scheduler.advanceTimeBy(Duration.ofSeconds(1));

            // Assert
            EncounterSession second = service.findSession(EncounterId.of("rescue")).orElseThrow();
            assertEquals(EncounterSessionState.RUNNING, second.state());
            assertEquals(4, second.entityIds().size());
            assertEquals(0, second.wave().secondsUntilSpawn());
            verify(spawner, times(4)).spawn(any(), any(), eq(EnemyKey.minecraft("skeleton")));

            // Act
            second.entityIds().forEach(service::enemyDefeated);

            // Assert
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
        }

        @Test
        void releasesFinishedSessionAndIgnoresDuplicateDeaths() {
            // Arrange
            Encounter encounter = new Encounter(EncounterId.of("rescue"), spawn,
                    List.of(new EncounterWave(0,
                            List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)))),
                    180);
            when(registry.getAll()).thenReturn(Map.of(EncounterId.of("rescue"), encounter));
            when(spawner.spawn(any(), any(), any())).thenReturn(
                    CompletableFuture.completedFuture(firstEntityId));
            service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
            assertEquals(1, service.findSessionsForPlayer(playerId).size());

            // Act
            service.enemyDefeated(firstEntityId);
            service.enemyDefeated(firstEntityId);
            service.enemyDefeated(UUID.randomUUID());

            // Assert
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
            assertTrue(service.findSessionByEntity(firstEntityId).isEmpty());
            assertTrue(service.findSessionsForPlayer(playerId).isEmpty());
            verify(spawner).spawn(any(), any(), any());
            verify(spawner, never()).remove(any());
        }

        @Test
        void rollsBackPartialSpawnAndReleasesSessionOnLaterWaveFailure() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            when(spawner.spawn(any(), any(), any())).thenReturn(
                    CompletableFuture.completedFuture(firstEntityId),
                    CompletableFuture.completedFuture(secondEntityId),
                    CompletableFuture.failedFuture(new IllegalStateException("second wave failed")));
            when(spawner.remove(secondEntityId)).thenReturn(CompletableFuture.completedFuture(null));
            service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();

            // Act
            service.enemyDefeated(firstEntityId);
            scheduler.advanceTimeBy(Duration.ofSeconds(5));

            // Assert
            verify(spawner).remove(secondEntityId);
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
            assertTrue(service.findSessionByEntity(secondEntityId).isEmpty());
        }

        @Test
        void doesNotAdvanceWhileInitialSpawningIsPending() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 2)));
            CompletableFuture<UUID> pendingSecondEnemy = new CompletableFuture<>();
            when(spawner.spawn(any(), any(), any())).thenReturn(
                    CompletableFuture.completedFuture(firstEntityId), pendingSecondEnemy);
            CompletableFuture<EncounterStartResult> start = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture();

            // Act
            service.enemyDefeated(firstEntityId);

            // Assert
            assertFalse(start.isDone());
            assertEquals(1, service.findSession(EncounterId.of("rescue")).orElseThrow().wave().number());

            // Act
            pendingSecondEnemy.complete(secondEntityId);

            // Assert
            assertEquals(EncounterStartResult.STARTED, start.join());
            assertEquals(Set.of(secondEntityId),
                    service.findSession(EncounterId.of("rescue")).orElseThrow().entityIds());
        }

        @Test
        void advancesOnceForConcurrentFinalDeaths() throws Exception {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 2)));
            when(spawner.spawn(any(), any(), any())).thenAnswer(
                    ignored -> CompletableFuture.completedFuture(UUID.randomUUID()));
            service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
            List<UUID> enemies = List.copyOf(service.findSession(EncounterId.of("rescue")).orElseThrow().entityIds());
            CountDownLatch runTogether = new CountDownLatch(1);

            // Act
            try (var executor = Executors.newFixedThreadPool(2)) {
                var firstDeath = executor.submit(() -> {
                    runTogether.await();
                    service.enemyDefeated(enemies.getFirst());
                    return null;
                });
                var lastDeath = executor.submit(() -> {
                    runTogether.await();
                    service.enemyDefeated(enemies.getLast());
                    return null;
                });
                runTogether.countDown();
                firstDeath.get(10, TimeUnit.SECONDS);
                lastDeath.get(10, TimeUnit.SECONDS);
            }
            scheduler.advanceTimeBy(Duration.ofSeconds(5));

            // Assert
            verify(spawner, times(4)).spawn(any(), any(), eq(EnemyKey.minecraft("skeleton")));
            assertEquals(4, service.findSession(EncounterId.of("rescue")).orElseThrow().entityIds().size());
        }
    }

    @Nested
    class LifecycleEvents {

        @Test
        void publishesReservationBeforeSpawningAndOnlyOnceForRepeatedStarts() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
            when(spawner.spawn(any(), any(), any())).thenReturn(pendingSpawn);
            ArgumentCaptor<EncounterSessionLifecycleEvent> lifecycle =
                    ArgumentCaptor.forClass(EncounterSessionLifecycleEvent.class);

            // Act
            service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"));
            EncounterStartResult repeated = service.start(UUID.randomUUID(), NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture().join();
            pendingSpawn.complete(firstEntityId);

            // Assert
            var order = inOrder(eventPublisher, spawner);
            order.verify(eventPublisher).publish(lifecycle.capture());
            order.verify(spawner).spawn(any(), any(), any());
            order.verifyNoMoreInteractions();
            assertEquals(EncounterStartResult.ALREADY_RUNNING, repeated);
            EncounterSessionLifecycleEvent reserved = lifecycle.getValue();
            assertEquals(EncounterSessionLifecycleEvent.Type.RESERVED, reserved.type());
            assertEquals(playerId, reserved.session().playerId());
            assertEquals(EncounterSessionState.STARTING, reserved.session().state());
            assertTrue(reserved.session().entityIds().isEmpty());
            assertEquals(reserved.session().id(), service.findSession(EncounterId.of("rescue")).orElseThrow().id());
        }

        @Test
        void publishesReleaseOnlyAfterPendingRemovalCompletes() {
            // Arrange
            startSingleEnemy();
            EncounterSession session = service.findSession(EncounterId.of("rescue")).orElseThrow();
            CompletableFuture<Void> pendingRemoval = new CompletableFuture<>();
            when(spawner.remove(firstEntityId)).thenReturn(pendingRemoval);
            ArgumentCaptor<EncounterSessionLifecycleEvent> lifecycle =
                    ArgumentCaptor.forClass(EncounterSessionLifecycleEvent.class);

            // Act
            CompletableFuture<Boolean> stopped = service.stop(session.id()).toCompletableFuture();

            // Assert
            assertFalse(stopped.isDone());
            verify(eventPublisher).publish(any(EncounterSessionLifecycleEvent.class));

            // Act
            pendingRemoval.complete(null);

            // Assert
            assertTrue(stopped.join());
            verify(eventPublisher, times(2)).publish(lifecycle.capture());
            EncounterSessionLifecycleEvent released = lifecycle.getAllValues().getLast();
            assertEquals(EncounterSessionLifecycleEvent.Type.RELEASED, released.type());
            assertEquals(session.id(), released.session().id());
            assertTrue(released.session().entityIds().isEmpty());
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
        }

        @Test
        void doesNotPublishReleaseForFailedCleanupUntilRetrySucceeds() {
            // Arrange
            startSingleEnemy();
            UUID sessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();
            when(spawner.remove(firstEntityId)).thenReturn(
                    CompletableFuture.failedFuture(new IllegalStateException("remove failed")),
                    CompletableFuture.completedFuture(null));
            ArgumentCaptor<EncounterSessionLifecycleEvent> lifecycle =
                    ArgumentCaptor.forClass(EncounterSessionLifecycleEvent.class);

            // Act
            CompletableFuture<Boolean> failedStop = service.stop(sessionId).toCompletableFuture();

            // Assert
            assertThrows(CompletionException.class, failedStop::join);
            verify(eventPublisher).publish(any(EncounterSessionLifecycleEvent.class));
            assertTrue(service.findSession(EncounterId.of("rescue")).isPresent());

            // Act
            assertTrue(service.stop(sessionId).toCompletableFuture().join());

            // Assert
            verify(eventPublisher, times(2)).publish(lifecycle.capture());
            assertEquals(EncounterSessionLifecycleEvent.Type.RELEASED,
                    lifecycle.getAllValues().getLast().type());
        }

        @Test
        void allowsObserverToStopReservationWithoutSpawningOrStrandingCleanup() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            doAnswer(invocation -> {
                EncounterSessionLifecycleEvent event = invocation.getArgument(0);
                if (event.type() == EncounterSessionLifecycleEvent.Type.RESERVED) {
                    service.stop(event.session().id());
                }
                return null;
            }).when(eventPublisher).publish(any(EncounterSessionLifecycleEvent.class));

            // Act
            EncounterStartResult result = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture().join();

            // Assert
            assertEquals(EncounterStartResult.ABORTED, result);
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
            verifyNoInteractions(spawner);
            verify(eventPublisher, times(2)).publish(any(EncounterSessionLifecycleEvent.class));
        }

        @Test
        void observerFailuresDoNotInterruptSpawningOrCleanup() {
            // Arrange
            registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
            when(spawner.spawn(any(), any(), any())).thenReturn(
                    CompletableFuture.completedFuture(firstEntityId));
            when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));
            doThrow(new IllegalStateException("observer failed")).when(eventPublisher).publish(any());

            // Act
            EncounterStartResult result = service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue"))
                    .toCompletableFuture().join();
            UUID sessionId = service.findSession(EncounterId.of("rescue")).orElseThrow().id();
            boolean stopped = service.stop(sessionId).toCompletableFuture().join();

            // Assert
            assertEquals(EncounterStartResult.STARTED, result);
            assertTrue(stopped);
            assertTrue(service.findSession(EncounterId.of("rescue")).isEmpty());
            assertTrue(service.findSessionByEntity(firstEntityId).isEmpty());
        }
    }

    private void startSingleEnemy() {
        registerEncounter(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1)));
        when(spawner.spawn(any(), any(), any())).thenReturn(
                CompletableFuture.completedFuture(firstEntityId));
        service.start(playerId, NpcId.of("farmer"), EncounterId.of("rescue")).toCompletableFuture().join();
    }

    private void registerEncounter(int delaySeconds, List<EncounterEnemy> enemies) {
        Encounter encounter = new Encounter(EncounterId.of("rescue"), spawn,
                List.of(new EncounterWave(delaySeconds, enemies),
                        new EncounterWave(5,
                                List.of(new EncounterEnemy(EnemyKey.minecraft("skeleton"), 4)))),
                180);
        when(registry.getAll()).thenReturn(Map.of(encounter.id(), encounter));
    }
}
