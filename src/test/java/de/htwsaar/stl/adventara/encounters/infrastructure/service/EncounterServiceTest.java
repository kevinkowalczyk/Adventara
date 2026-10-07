package de.htwsaar.stl.adventara.encounters.infrastructure.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.TaskHandle;
import de.htwsaar.stl.adventara.TestPlatformTaskScheduler;
import de.htwsaar.stl.adventara.encounters.domain.exception.EncounterSpawnException;
import de.htwsaar.stl.adventara.encounters.domain.model.Encounter;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterCenter;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterEnemy;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterSpawn;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterWave;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSession;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSessionState;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterEntitySpawner;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStartResult;
import de.htwsaar.stl.adventara.encounters.infrastructure.registry.EncounterRegistry;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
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
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class EncounterServiceTest {
    private final EncounterRegistry registry = mock(EncounterRegistry.class);
    private final EncounterEntitySpawner spawner = mock(EncounterEntitySpawner.class);
    private final TestPlatformTaskScheduler scheduler = new TestPlatformTaskScheduler();
    private final EncounterServiceImpl service =
            new EncounterServiceImpl(registry, spawner, scheduler);
    private final PlatformTaskScheduler failingScheduler = mock(PlatformTaskScheduler.class);
    private final EncounterServiceImpl delayedService =
            new EncounterServiceImpl(registry, spawner, failingScheduler);
    private final UUID playerId = UUID.randomUUID();
    private final UUID firstEntityId = UUID.randomUUID();
    private final UUID secondEntityId = UUID.randomUUID();
    private final EncounterSpawn spawn =
            new EncounterSpawn("world", new EncounterCenter(10, 20), 8);

    @Test
    void start_ShouldRejectUnknownEncounterWithoutSpawning() {
        // Arrange
        when(registry.getAll()).thenReturn(Map.of());
        // Act
        EncounterStartResult result = service.start(playerId, "farmer", "unknown")
                .toCompletableFuture().join();
        // Assert
        assertEquals(EncounterStartResult.UNKNOWN_ENCOUNTER, result);
        verifyNoInteractions(spawner);
        assertTrue(service.findSession("unknown").isEmpty());
    }

    @Test
    void start_ShouldSpawnExactInitialWaveAndAssignSession() {
        // Arrange
        registerEncounter(0, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 2),
                new EncounterEnemy(QuestTargetType.ARCHER, 1)));
        UUID archerId = UUID.randomUUID();
        when(spawner.spawn(any(), eq(spawn), any())).thenReturn(
                CompletableFuture.completedFuture(firstEntityId),
                CompletableFuture.completedFuture(secondEntityId),
                CompletableFuture.completedFuture(archerId));
        // Act
        EncounterStartResult result = service.start(playerId, "farmer", "rescue")
                .toCompletableFuture().join();
        // Assert
        assertEquals(EncounterStartResult.STARTED, result);
        var order = inOrder(spawner);
        order.verify(spawner, times(2)).spawn(any(), eq(spawn), eq(QuestTargetType.GOBLIN));
        order.verify(spawner).spawn(any(), eq(spawn), eq(QuestTargetType.ARCHER));
        order.verifyNoMoreInteractions();
        EncounterSession session = service.findSession("rescue").orElseThrow();
        assertEquals(playerId, session.playerId());
        assertEquals("farmer", session.npcId());
        assertEquals("rescue", session.encounterId());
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
    void start_ShouldWaitForInitialDelayAndSpawnCompletion() {
        // Arrange
        registerEncounter(5, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 1)));
        CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
        when(spawner.spawn(any(), any(), any())).thenReturn(pendingSpawn);
        // Act
        CompletableFuture<EncounterStartResult> result = service.start(playerId, "farmer", "rescue")
                .toCompletableFuture();
        scheduler.advanceTimeBy(Duration.ofSeconds(4));
        // Assert
        assertFalse(result.isDone());
        verifyNoInteractions(spawner);
        assertEquals(EncounterSessionState.STARTING,
                service.findSession("rescue").orElseThrow().state());
        scheduler.advanceTimeBy(Duration.ofSeconds(1));
        assertFalse(result.isDone());
        pendingSpawn.complete(firstEntityId);
        assertEquals(EncounterStartResult.STARTED, result.join());
    }

    @Test
    void start_ShouldReserveEncounterAcrossConcurrentPlayers() throws Exception {
        // Arrange
        registerEncounter(0, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 1)));
        CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
        when(spawner.spawn(any(), any(), any())).thenReturn(pendingSpawn);
        CountDownLatch startTogether = new CountDownLatch(1);
        // Act
        try (var executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> {
                startTogether.await();
                return service.start(playerId, "farmer", "rescue");
            });
            var second = executor.submit(() -> {
                startTogether.await();
                return service.start(UUID.randomUUID(), "farmer", "rescue");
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
    void start_ShouldRollbackOnAsynchronousSpawnFailureAndAllowRetry() {
        // Arrange
        registerEncounter(0, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 2)));
        when(spawner.spawn(any(), any(), any())).thenReturn(
                CompletableFuture.completedFuture(firstEntityId),
                CompletableFuture.failedFuture(new IllegalStateException("chunk unavailable")));
        when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));
        // Act
        EncounterStartResult result = service.start(playerId, "farmer", "rescue")
                .toCompletableFuture().join();
        // Assert
        assertEquals(EncounterStartResult.FAILED, result);
        verify(spawner).remove(firstEntityId);
        assertTrue(service.findSession("rescue").isEmpty());
        assertTrue(service.findSessionByEntity(firstEntityId).isEmpty());
        when(spawner.spawn(any(), any(), any())).thenAnswer(
                ignored -> CompletableFuture.completedFuture(UUID.randomUUID()));
        assertEquals(EncounterStartResult.STARTED,
                service.start(playerId, "farmer", "rescue").toCompletableFuture().join());
    }

    @Test
    void start_ShouldReleaseReservationOnSynchronousSpawnFailure() {
        // Arrange
        registerEncounter(0, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 1)));
        when(spawner.spawn(any(), any(), any()))
                .thenThrow(new IllegalStateException("spawn failed"));
        // Act
        EncounterStartResult result = service.start(playerId, "farmer", "rescue")
                .toCompletableFuture().join();
        // Assert
        assertEquals(EncounterStartResult.FAILED, result);
        assertTrue(service.findSession("rescue").isEmpty());
        verify(spawner, never()).remove(any());
    }

    @Test
    void stop_ShouldWaitForPendingSpawnAndRemoveLateEntityWithoutSpawningNextEnemy() {
        // Arrange
        registerEncounter(0, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 2)));
        CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
        when(spawner.spawn(any(), any(), any())).thenReturn(pendingSpawn);
        when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));
        CompletionStage<EncounterStartResult> start = service.start(playerId, "farmer", "rescue");
        UUID sessionId = service.findSession("rescue").orElseThrow().id();
        // Act
        CompletableFuture<Boolean> stop = service.stop(sessionId).toCompletableFuture();
        // Assert
        assertFalse(stop.isDone());
        assertEquals(EncounterSessionState.STOPPING,
                service.findSession("rescue").orElseThrow().state());
        pendingSpawn.complete(firstEntityId);
        assertTrue(stop.join());
        assertEquals(EncounterStartResult.ABORTED, start.toCompletableFuture().join());
        verify(spawner).spawn(any(), any(), any());
        verify(spawner).remove(firstEntityId);
        assertTrue(service.findSession("rescue").isEmpty());
    }

    @Test
    void stop_ShouldCancelPendingDelayAndSettleStartWithoutSpawning() {
        // Arrange
        registerEncounter(5, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 1)));
        CompletionStage<EncounterStartResult> start = service.start(playerId, "farmer", "rescue");
        UUID sessionId = service.findSession("rescue").orElseThrow().id();
        // Act
        boolean stopped = service.stop(sessionId).toCompletableFuture().join();
        scheduler.advanceTimeBy(Duration.ofSeconds(10));
        // Assert
        assertTrue(stopped);
        assertEquals(EncounterStartResult.ABORTED, start.toCompletableFuture().join());
        verifyNoInteractions(spawner);
        assertTrue(service.findSession("rescue").isEmpty());
    }

    @Test
    void stop_ShouldShareCleanupAndKeepReservationUntilRemovalCompletes() {
        // Arrange
        startSingleEnemy();
        UUID sessionId = service.findSession("rescue").orElseThrow().id();
        CompletableFuture<Void> pendingRemoval = new CompletableFuture<>();
        when(spawner.remove(firstEntityId)).thenReturn(pendingRemoval);
        // Act
        CompletableFuture<Boolean> first = service.stop(sessionId).toCompletableFuture();
        CompletableFuture<Boolean> second = service.stop(sessionId).toCompletableFuture();
        // Assert
        assertFalse(first.isDone());
        assertFalse(second.isDone());
        assertEquals(EncounterStartResult.ALREADY_RUNNING,
                service.start(UUID.randomUUID(), "farmer", "rescue").toCompletableFuture().join());
        verify(spawner).remove(firstEntityId);
        pendingRemoval.complete(null);
        assertTrue(first.join());
        assertTrue(second.join());
        assertTrue(service.findSessionByEntity(firstEntityId).isEmpty());
        assertFalse(service.stop(sessionId).toCompletableFuture().join());
    }

    @Test
    void stop_ShouldRetainFailedEntitiesAndRetryOnlyFailedRemovals() {
        // Arrange
        registerEncounter(0, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 2)));
        when(spawner.spawn(any(), any(), any())).thenReturn(
                CompletableFuture.completedFuture(firstEntityId),
                CompletableFuture.completedFuture(secondEntityId));
        service.start(playerId, "farmer", "rescue").toCompletableFuture().join();
        UUID sessionId = service.findSession("rescue").orElseThrow().id();
        when(spawner.remove(firstEntityId)).thenThrow(new IllegalStateException("remove failed"));
        when(spawner.remove(secondEntityId)).thenReturn(CompletableFuture.completedFuture(null));
        // Act
        CompletableFuture<Boolean> stop = service.stop(sessionId).toCompletableFuture();
        // Assert
        assertThrows(CompletionException.class, stop::join);
        assertEquals(Set.of(firstEntityId),
                service.findSession("rescue").orElseThrow().entityIds());
        assertTrue(service.findSessionByEntity(firstEntityId).isPresent());
        assertTrue(service.findSessionByEntity(secondEntityId).isEmpty());
        assertEquals(EncounterStartResult.ALREADY_RUNNING,
                service.start(playerId, "farmer", "rescue").toCompletableFuture().join());
        doReturn(CompletableFuture.completedFuture(null)).when(spawner).remove(firstEntityId);
        assertTrue(service.stop(sessionId).toCompletableFuture().join());
        verify(spawner, times(2)).remove(firstEntityId);
        verify(spawner).remove(secondEntityId);
        assertTrue(service.findSession("rescue").isEmpty());
    }

    @Test
    void start_ShouldRetainReservationWhenRollbackFails() {
        // Arrange
        registerEncounter(0, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 2)));
        when(spawner.spawn(any(), any(), any())).thenReturn(
                CompletableFuture.completedFuture(firstEntityId),
                CompletableFuture.failedFuture(new IllegalStateException("spawn failed")));
        when(spawner.remove(firstEntityId)).thenReturn(
                CompletableFuture.failedFuture(new IllegalStateException("remove failed")));
        // Act
        CompletableFuture<EncounterStartResult> start = service.start(playerId, "farmer", "rescue")
                .toCompletableFuture();
        // Assert
        assertThrows(CompletionException.class, start::join);
        EncounterSession session = service.findSession("rescue").orElseThrow();
        assertEquals(EncounterSessionState.STOPPING, session.state());
        assertEquals(Set.of(firstEntityId), session.entityIds());
        when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));
        assertTrue(service.stop(session.id()).toCompletableFuture().join());
    }

    @Test
    void start_ShouldContinueWhenCallerCancelsReturnedFuture() {
        // Arrange
        registerEncounter(0, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 1)));
        CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
        when(spawner.spawn(any(), any(), any())).thenReturn(pendingSpawn);
        // Act
        CompletableFuture<EncounterStartResult> start = service.start(playerId, "farmer", "rescue")
                .toCompletableFuture();
        start.cancel(false);
        pendingSpawn.complete(firstEntityId);
        // Assert
        assertEquals(EncounterSessionState.RUNNING,
                service.findSession("rescue").orElseThrow().state());
        assertTrue(service.findSessionByEntity(firstEntityId).isPresent());
    }

    @Test
    void stop_ShouldContinueCleanupWhenCallerCancelsReturnedFuture() {
        // Arrange
        startSingleEnemy();
        UUID sessionId = service.findSession("rescue").orElseThrow().id();
        CompletableFuture<Void> pendingRemoval = new CompletableFuture<>();
        when(spawner.remove(firstEntityId)).thenReturn(pendingRemoval);
        // Act
        service.stop(sessionId).toCompletableFuture().cancel(false);
        pendingRemoval.complete(null);
        // Assert
        assertTrue(service.findSession("rescue").isEmpty());
        assertTrue(service.findSessionByEntity(firstEntityId).isEmpty());
    }

    @Test
    void stop_ShouldNotStopReplacementSessionUsingOldSessionId() {
        // Arrange
        startSingleEnemy();
        UUID oldSessionId = service.findSession("rescue").orElseThrow().id();
        when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));
        service.stop(oldSessionId).toCompletableFuture().join();
        when(spawner.spawn(any(), any(), any())).thenReturn(
                CompletableFuture.completedFuture(secondEntityId));
        service.start(playerId, "farmer", "rescue").toCompletableFuture().join();
        // Act
        boolean stopped = service.stop(oldSessionId).toCompletableFuture().join();
        // Assert
        assertFalse(stopped);
        assertEquals(Set.of(secondEntityId),
                service.findSession("rescue").orElseThrow().entityIds());
        verify(spawner, never()).remove(secondEntityId);
    }

    @Test
    void start_ShouldReleaseReservationWhenDelaySchedulingFails() {
        // Arrange
        registerEncounter(5, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 1)));
        when(failingScheduler.scheduleAsync(any(), any()))
                .thenThrow(new IllegalStateException("shutdown"));
        // Act
        EncounterStartResult result = delayedService.start(playerId, "farmer", "rescue")
                .toCompletableFuture().join();
        // Assert
        assertEquals(EncounterStartResult.FAILED, result);
        assertTrue(delayedService.findSession("rescue").isEmpty());
        verifyNoInteractions(spawner);
    }

    @Test
    void stop_ShouldNotAutomaticallyRetryFailedCleanupWhileStartIsPending() {
        // Arrange
        registerEncounter(0, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 2)));
        CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
        when(spawner.spawn(any(), any(), any())).thenReturn(pendingSpawn);
        when(spawner.remove(firstEntityId)).thenReturn(
                CompletableFuture.failedFuture(new IllegalStateException("remove failed")));
        CompletionStage<EncounterStartResult> start = service.start(playerId, "farmer", "rescue");
        UUID sessionId = service.findSession("rescue").orElseThrow().id();
        // Act
        CompletableFuture<Boolean> stop = service.stop(sessionId).toCompletableFuture();
        pendingSpawn.complete(firstEntityId);
        // Assert
        assertThrows(CompletionException.class, stop::join);
        assertThrows(CompletionException.class, () -> start.toCompletableFuture().join());
        verify(spawner).remove(firstEntityId);
        assertEquals(Set.of(firstEntityId),
                service.findSession("rescue").orElseThrow().entityIds());
    }

    @Test
    void stop_ShouldFinishCleanupEvenWhenTaskCancellationThrows() {
        // Arrange
        registerEncounter(5, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 1)));
        TaskHandle handle = mock(TaskHandle.class);
        ArgumentCaptor<Runnable> delayedTask = ArgumentCaptor.forClass(Runnable.class);
        when(failingScheduler.scheduleAsync(any(), delayedTask.capture())).thenReturn(handle);
        doThrow(new IllegalStateException("scheduler shutdown")).when(handle).cancel();
        CompletionStage<EncounterStartResult> start = delayedService.start(playerId, "farmer",
                "rescue");
        UUID sessionId = delayedService.findSession("rescue").orElseThrow().id();
        // Act
        boolean stopped = delayedService.stop(sessionId).toCompletableFuture().join();
        delayedTask.getValue().run();
        // Assert
        assertTrue(stopped);
        assertEquals(EncounterStartResult.ABORTED, start.toCompletableFuture().join());
        assertTrue(delayedService.findSession("rescue").isEmpty());
        verifyNoInteractions(spawner);
    }

    @Test
    void start_ShouldKeepDifferentEncounterSessionsIndependent() {
        // Arrange
        Encounter first = new Encounter("rescue", spawn,
                List.of(new EncounterWave(0,
                        List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 1)))),
                180);
        Encounter second = new Encounter("ambush", spawn, first.waves(), 180);
        when(registry.getAll()).thenReturn(Map.of(first.id(), first, second.id(), second));
        when(spawner.spawn(any(), any(), any())).thenReturn(
                CompletableFuture.completedFuture(firstEntityId),
                CompletableFuture.completedFuture(secondEntityId));
        when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));
        // Act
        service.start(playerId, "farmer", first.id()).toCompletableFuture().join();
        service.start(playerId, "guard", second.id()).toCompletableFuture().join();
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
    void stop_ShouldWaitForEveryRemovalEvenIfAnotherRemovalFails() {
        // Arrange
        registerEncounter(0, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 2)));
        when(spawner.spawn(any(), any(), any())).thenReturn(
                CompletableFuture.completedFuture(firstEntityId),
                CompletableFuture.completedFuture(secondEntityId));
        service.start(playerId, "farmer", "rescue").toCompletableFuture().join();
        UUID sessionId = service.findSession("rescue").orElseThrow().id();
        CompletableFuture<Void> pendingRemoval = new CompletableFuture<>();
        when(spawner.remove(firstEntityId)).thenReturn(
                CompletableFuture.failedFuture(new IllegalStateException("remove failed")));
        when(spawner.remove(secondEntityId)).thenReturn(pendingRemoval);
        // Act
        CompletableFuture<Boolean> stop = service.stop(sessionId).toCompletableFuture();
        // Assert
        assertFalse(stop.isDone());
        pendingRemoval.complete(null);
        assertThrows(CompletionException.class, stop::join);
        assertEquals(Set.of(firstEntityId),
                service.findSession("rescue").orElseThrow().entityIds());
        verify(spawner).remove(firstEntityId);
        verify(spawner).remove(secondEntityId);
    }

    @Test
    void stop_ShouldIgnoreUnknownSessionWithoutPlatformCalls() {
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
    void start_ShouldRejectMissingIdentifiersBeforeReservingSession() {
        // Arrange
        String blankId = " ";
        // Act / Assert
        assertThrows(NullPointerException.class, () -> service.start(null, "farmer", "rescue"));
        assertThrows(NullPointerException.class, () -> service.start(playerId, null, "rescue"));
        assertThrows(NullPointerException.class, () -> service.start(playerId, "farmer", null));
        assertThrows(IllegalArgumentException.class, () -> service.start(playerId, blankId,
                "rescue"));
        assertThrows(IllegalArgumentException.class, () -> service.start(playerId, "farmer",
                blankId));
        verifyNoInteractions(registry, spawner);
    }

    @Test
    void stop_ShouldShareFailedCleanupWhenSpawnCompletesConcurrently() throws Exception {
        // Arrange
        when(spawner.remove(any())).thenReturn(
                CompletableFuture.failedFuture(new IllegalStateException("remove failed")));
        try (var executor = Executors.newFixedThreadPool(2)) {
            for (int iteration = 0; iteration < 50; iteration++) {
                String encounterId = "rescue_" + iteration;
                Encounter encounter = new Encounter(encounterId, spawn,
                        List.of(new EncounterWave(0,
                                List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 1)))), 180);
                when(registry.getAll()).thenReturn(Map.of(encounterId, encounter));
                CompletableFuture<UUID> pendingSpawn = new CompletableFuture<>();
                when(spawner.spawn(any(), any(), any())).thenReturn(pendingSpawn);
                UUID entityId = UUID.randomUUID();
                CompletionStage<EncounterStartResult> start = service.start(
                        playerId, "farmer", encounterId);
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
    void start_ShouldTrackPartialSpawnWhenAdapterRollbackFails() {
        // Arrange
        registerEncounter(0, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 1)));
        when(spawner.spawn(any(), any(), any())).thenReturn(CompletableFuture.failedFuture(
                new EncounterSpawnException(firstEntityId,
                        new IllegalStateException("partial spawn"))));
        when(spawner.remove(firstEntityId)).thenReturn(
                CompletableFuture.failedFuture(new IllegalStateException("remove failed")));
        // Act
        CompletableFuture<EncounterStartResult> start = service.start(playerId, "farmer", "rescue")
                .toCompletableFuture();
        // Assert
        assertThrows(CompletionException.class, start::join);
        EncounterSession retained = service.findSession("rescue").orElseThrow();
        assertEquals(Set.of(firstEntityId), retained.entityIds());
        assertEquals(retained, service.findSessionByEntity(firstEntityId).orElseThrow());
        assertEquals(EncounterSessionState.STOPPING, retained.state());
        when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));
        assertTrue(service.stop(retained.id()).toCompletableFuture().join());
        assertTrue(service.findSession("rescue").isEmpty());
    }

    @Test
    void start_ShouldCleanSynchronousPartialSpawnFailureBeforeReleasingSession() {
        // Arrange
        registerEncounter(0, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 1)));
        when(spawner.spawn(any(), any(), any())).thenThrow(
                new EncounterSpawnException(firstEntityId,
                        new IllegalStateException("partial spawn")));
        when(spawner.remove(firstEntityId)).thenReturn(CompletableFuture.completedFuture(null));
        // Act
        EncounterStartResult result = service.start(playerId, "farmer", "rescue")
                .toCompletableFuture().join();
        // Assert
        assertEquals(EncounterStartResult.FAILED, result);
        verify(spawner).remove(firstEntityId);
        assertTrue(service.findSession("rescue").isEmpty());
        assertTrue(service.findSessionByEntity(firstEntityId).isEmpty());
    }

    private void startSingleEnemy() {
        registerEncounter(0, List.of(new EncounterEnemy(QuestTargetType.GOBLIN, 1)));
        when(spawner.spawn(any(), any(), any())).thenReturn(
                CompletableFuture.completedFuture(firstEntityId));
        service.start(playerId, "farmer", "rescue").toCompletableFuture().join();
    }

    private void registerEncounter(int delaySeconds, List<EncounterEnemy> enemies) {
        Encounter encounter = new Encounter("rescue", spawn,
                List.of(new EncounterWave(delaySeconds, enemies),
                        new EncounterWave(5,
                                List.of(new EncounterEnemy(QuestTargetType.ARCHER, 4)))),
                180);
        when(registry.getAll()).thenReturn(Map.of(encounter.id(), encounter));
    }
}
