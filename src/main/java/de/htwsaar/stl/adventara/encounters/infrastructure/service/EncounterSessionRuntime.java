package de.htwsaar.stl.adventara.encounters.infrastructure.service;

import de.htwsaar.stl.adventara.TaskHandle;
import de.htwsaar.stl.adventara.encounters.domain.model.Encounter;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSession;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSessionState;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterWaveProgress;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Serializes session bookkeeping; platform calls and future completion happen outside its lock. */
final class EncounterSessionRuntime {

    final Encounter encounter;
    final UUID id = UUID.randomUUID();
    private EncounterWaveRuntime wave;
    private final UUID playerId;
    private final String npcId;
    private final Set<UUID> entities = new LinkedHashSet<>();
    private EncounterSessionState state = EncounterSessionState.STARTING;
    private TaskHandle delayTask;
    private CompletableFuture<Boolean> cleanup;

    EncounterSessionRuntime(Encounter encounter, UUID playerId, String npcId) {
        this.encounter = encounter;
        this.playerId = playerId;
        this.npcId = npcId;
        wave = new EncounterWaveRuntime(0, encounter.waves().getFirst());
    }

    synchronized EncounterSession snapshot() {
        return new EncounterSession(id, playerId, npcId, encounter.id(), state, entities,
                new EncounterWaveProgress(wave.index + 1, encounter.waves().size(),
                        wave.totalEnemies, wave.definition.delaySeconds(),
                        wave.secondsUntilSpawn()));
    }

    synchronized boolean isStopping() {
        return state == EncounterSessionState.STOPPING;
    }

    synchronized boolean markRunning() {
        if (isStopping()) {
            return false;
        }
        state = EncounterSessionState.RUNNING;
        return true;
    }

    synchronized EncounterWaveRuntime wave() {
        return wave;
    }

    synchronized boolean setDelayTask(EncounterWaveRuntime scheduledWave, TaskHandle handle) {
        if (wave != scheduledWave || isStopping()) {
            return true;
        }
        delayTask = handle;
        return false;
    }

    synchronized void beginSpawning(EncounterWaveRuntime startingWave) {
        if (wave == startingWave && !isStopping()) {
            state = EncounterSessionState.STARTING;
        }
    }

    synchronized EncounterWaveRuntime claimNextWaveIfCleared() {
        if (state != EncounterSessionState.RUNNING || !entities.isEmpty()
                || wave.index + 1 >= encounter.waves().size()) {
            return null;
        }
        wave = new EncounterWaveRuntime(wave.index + 1, encounter.waves().get(wave.index + 1));
        delayTask = null;
        state = EncounterSessionState.WAITING;
        return wave;
    }

    synchronized boolean isCompleted() {
        return state == EncounterSessionState.RUNNING && entities.isEmpty()
                && wave.index + 1 == encounter.waves().size();
    }

    synchronized void addEntity(UUID entityId) {
        if (!entities.add(entityId)) {
            throw new IllegalStateException("Spawner returned a duplicate entity ID: " + entityId);
        }
    }

    synchronized void removeEntity(UUID entityId) {
        entities.remove(entityId);
    }

    synchronized StopOperation beginStop() {
        state = EncounterSessionState.STOPPING;
        boolean startsCleanup = cleanup == null;
        if (startsCleanup) {
            cleanup = new CompletableFuture<>();
        }
        return new StopOperation(delayTask, cleanup, startsCleanup, wave);
    }

    record StopOperation(
            TaskHandle delayTask,
            CompletableFuture<Boolean> completion,
            boolean startsCleanup,
            EncounterWaveRuntime wave
    ) {}

    synchronized void allowCleanupRetry(CompletableFuture<Boolean> attempt) {
        if (cleanup == attempt) {
            cleanup = null;
        }
    }
}
