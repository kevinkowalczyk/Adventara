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
import org.junit.jupiter.api.Nested;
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

    @Nested
    class Lifecycle {

        @Test
        void waitsForDefeatedEnemiesBeforeAdvancingAndSpawningAgain() {
            // Arrange
            EncounterWaveRuntime firstWave = session.wave();
            session.addEntity(entityId);

            // Act
            boolean firstSpawn = session.beginSpawning(firstWave);
            boolean firstRunning = session.markRunning(firstWave);
            EncounterWaveRuntime blockedWave = session.claimNextWaveIfCleared();

            // Assert
            assertTrue(firstSpawn);
            assertTrue(firstRunning);
            assertNull(blockedWave);

            // Act
            session.removeEntity(entityId);
            EncounterWaveRuntime nextWave = session.claimNextWaveIfCleared();

            // Assert
            assertNotNull(nextWave);
            assertEquals(EncounterSessionState.WAITING, session.snapshot().state());

            // Act
            boolean earlyRunning = session.markRunning(nextWave);

            // Assert
            assertFalse(earlyRunning);

            // Act
            boolean nextSpawn = session.beginSpawning(nextWave);

            // Assert
            assertTrue(nextSpawn);
            assertEquals(EncounterSessionState.STARTING, session.snapshot().state());

            // Act
            boolean nextRunning = session.markRunning(nextWave);

            // Assert
            assertTrue(nextRunning);
            assertTrue(session.isCompleted());
        }
    }

    @Nested
    class WaveCallbacks {

        @Test
        void rejectsEarlierWaveWithoutChangingCurrentState() {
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

            // Act
            boolean currentSpawn = session.beginSpawning(currentWave);
            boolean staleRunning = session.markRunning(earlierWave);

            // Assert
            assertTrue(currentSpawn);
            assertFalse(staleRunning);
            assertEquals(EncounterSessionState.STARTING, session.snapshot().state());
        }
    }

    @Nested
    class Stop {

        @Test
        void preventsWaveCallbacksFromRevivingSessionAndSharesCleanup() {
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

            // Act
            boolean lateSpawn = session.beginSpawning(wave);
            boolean lateRunning = session.markRunning(wave);
            EncounterWaveRuntime claimed = session.claimNextWaveIfCleared();

            // Assert
            assertFalse(lateSpawn);
            assertFalse(lateRunning);
            assertNull(claimed);
            assertFalse(session.isCompleted());
            assertEquals(EncounterSessionState.STOPPING, session.snapshot().state());
        }
    }

    @Nested
    class RunningWave {

        @Test
        void rejectsRepeatedSpawnAndCompletionCallbacks() {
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
    }

    @Nested
    class LateCompletion {

        @Test
        void doesNotRetryFailedCleanupAfterAnAbort() {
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
}
