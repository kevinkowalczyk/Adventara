package io.github.kevinkowalczyk.adventara.encounters.application.service;



import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.Encounter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterEnemy;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterWave;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSessionState;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EncounterSessionRuntimeTest {
    private final Encounter encounter = new Encounter(EncounterId.of("rescue"),
            new EncounterSpawn("world", new EncounterCenter(10, 20), 8),
            List.of(new EncounterWave(0, List.of(new EncounterEnemy(EnemyKey.minecraft("zombie"), 1))),
                    new EncounterWave(5, List.of(new EncounterEnemy(EnemyKey.minecraft("skeleton"), 1)))),
            180);
    private final EncounterSessionRuntime session =
            new EncounterSessionRuntime(encounter, UUID.randomUUID(), NpcId.of("farmer"), 1);
    private final UUID entityId = UUID.randomUUID();
    private final TaskHandle delayTask = mock(TaskHandle.class);

    @Test
    void lifecycle_ShouldWaitForDefeatedEnemiesBeforeAdvancingAndSpawningAgain() {
        // Arrange
        EncounterWaveRuntime firstWave = session.wave();
        session.addEntity(entityId);
        // Act / Assert
        assertTrue(session.beginSpawning(firstWave));
        assertTrue(session.markRunning(firstWave));
        assertNull(session.claimNextWaveIfCleared());
        session.removeEntity(entityId);
        EncounterWaveRuntime nextWave = session.claimNextWaveIfCleared();
        assertNotNull(nextWave);
        assertEquals(EncounterSessionState.WAITING, session.snapshot().state());
        assertFalse(session.markRunning(nextWave));
        assertTrue(session.beginSpawning(nextWave));
        assertEquals(EncounterSessionState.STARTING, session.snapshot().state());
        assertTrue(session.markRunning(nextWave));
        assertTrue(session.isCompleted());
    }

    @Test
    void waveCallbacks_ShouldRejectEarlierWaveWithoutChangingCurrentState() {
        // Arrange
        EncounterWaveRuntime earlierWave = session.wave();
        session.markRunning(earlierWave);
        EncounterWaveRuntime currentWave = session.claimNextWaveIfCleared();
        // Act
        boolean staleSpawn = session.beginSpawning(earlierWave);
        boolean staleCompletion = session.markRunning(earlierWave);
        boolean cancelStaleDelay = session.setDelayTask(earlierWave, delayTask);
        // Assert
        assertFalse(staleSpawn);
        assertFalse(staleCompletion);
        assertTrue(cancelStaleDelay);
        assertSame(currentWave, session.wave());
        assertEquals(EncounterSessionState.WAITING, session.snapshot().state());
        assertTrue(session.beginSpawning(currentWave));
        assertFalse(session.markRunning(earlierWave));
        assertEquals(EncounterSessionState.STARTING, session.snapshot().state());
    }

    @Test
    void stop_ShouldPreventWaveCallbacksFromRevivingSessionAndShareCleanup() {
        // Arrange
        EncounterWaveRuntime wave = session.wave();
        session.setDelayTask(wave, delayTask);
        // Act
        EncounterSessionRuntime.StopOperation firstStop = session.beginStop(EncounterOutcome.FAILED);
        EncounterSessionRuntime.StopOperation repeatedStop = session.beginStop(EncounterOutcome.FAILED);
        // Assert
        assertTrue(firstStop.startsCleanup());
        assertFalse(repeatedStop.startsCleanup());
        assertSame(firstStop.completion(), repeatedStop.completion());
        assertSame(delayTask, firstStop.delayTask());
        assertFalse(session.beginSpawning(wave));
        assertFalse(session.markRunning(wave));
        assertNull(session.claimNextWaveIfCleared());
        assertFalse(session.isCompleted());
        assertEquals(EncounterSessionState.STOPPING, session.snapshot().state());
    }

    @Test
    void runningWave_ShouldRejectRepeatedSpawnAndCompletionCallbacks() {
        // Arrange
        EncounterWaveRuntime wave = session.wave();
        session.addEntity(entityId);
        session.markRunning(wave);
        // Act
        boolean repeatedSpawn = session.beginSpawning(wave);
        boolean repeatedCompletion = session.markRunning(wave);
        // Assert
        assertFalse(repeatedSpawn);
        assertFalse(repeatedCompletion);
        assertEquals(EncounterSessionState.RUNNING, session.snapshot().state());
        assertEquals(1, session.snapshot().entityIds().size());
    }

    @Test
    void lateCompletion_ShouldNotRetryFailedCleanupAfterAnAbort() {
        // Arrange
        session.markRunning(session.wave());
        var aborted = session.beginStop(EncounterOutcome.FAILED);
        session.allowCleanupRetry(aborted.completion());
        // Act
        var lateCompletion = session.beginStop(EncounterOutcome.COMPLETED);
        var explicitRetry = session.beginStop(EncounterOutcome.FAILED);
        // Assert
        assertNull(lateCompletion);
        assertTrue(explicitRetry.startsCleanup());
        assertFalse(explicitRetry.firstStop());
        assertNull(explicitRetry.outcome());
        assertEquals(EncounterOutcome.FAILED, aborted.outcome());
    }
}
