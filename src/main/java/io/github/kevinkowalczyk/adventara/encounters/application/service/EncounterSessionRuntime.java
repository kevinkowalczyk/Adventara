package io.github.kevinkowalczyk.adventara.encounters.application.service;

import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.Encounter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSessionState;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterWaveProgress;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Serializes session bookkeeping; platform calls and future completion happen outside its lock. */
final class EncounterSessionRuntime {

    final Encounter encounter;
    final UUID id = UUID.randomUUID();
    final long playerGeneration;
    final CompletableFuture<Void> outcomeApplied = new CompletableFuture<>();
    private boolean started;
    private boolean finished;
    private TaskHandle timeoutTask;
    private EncounterWaveRuntime wave;
    private final UUID playerId;
    private final NpcId npcId;
    private final Set<UUID> entities = new LinkedHashSet<>();
    private EncounterSessionState state = EncounterSessionState.STARTING;
    private TaskHandle delayTask;
    private CompletableFuture<Boolean> cleanup;

    EncounterSessionRuntime(Encounter encounter, UUID playerId, NpcId npcId, long playerGeneration) {
        this.encounter = encounter;
        this.playerGeneration = playerGeneration;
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

    synchronized boolean markRunning(EncounterWaveRuntime spawnedWave) {
        if (wave != spawnedWave || state != EncounterSessionState.STARTING) {
            return false;
        }
        started = true;
        transitionTo(EncounterSessionState.RUNNING);
        return true;
    }

    synchronized boolean setTimeoutTask(TaskHandle task) {
        if (isStopping()) {
            return true;
        }
        timeoutTask = task;
        return false;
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

    synchronized boolean beginSpawning(EncounterWaveRuntime startingWave) {
        if (wave != startingWave || !state.canTransitionTo(EncounterSessionState.STARTING)) {
            return false;
        }
        transitionTo(EncounterSessionState.STARTING);
        return true;
    }

    synchronized EncounterWaveRuntime claimNextWaveIfCleared() {
        if (state != EncounterSessionState.RUNNING || !entities.isEmpty()
                || wave.index + 1 >= encounter.waves().size()) {
            return null;
        }
        wave = new EncounterWaveRuntime(wave.index + 1, encounter.waves().get(wave.index + 1));
        delayTask = null;
        transitionTo(EncounterSessionState.WAITING);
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

    synchronized StopOperation beginStop(EncounterOutcome requestedOutcome) {
        if (requestedOutcome == EncounterOutcome.COMPLETED && !isCompleted()) {
            return null;
        }
        boolean firstStop = !finished;
        EncounterOutcome outcome = firstStop && started ? requestedOutcome : null;
        finished = true;
        transitionTo(EncounterSessionState.STOPPING);
        boolean startsCleanup = cleanup == null;
        if (startsCleanup) {
            cleanup = new CompletableFuture<>();
        }
        return new StopOperation(delayTask, timeoutTask, cleanup, startsCleanup, wave,
                firstStop, outcome);
    }

    record StopOperation(
            TaskHandle delayTask,
            TaskHandle timeoutTask,
            CompletableFuture<Boolean> completion,
            boolean startsCleanup,
            EncounterWaveRuntime wave,
            boolean firstStop,
            EncounterOutcome outcome
    ) {}

    synchronized void allowCleanupRetry(CompletableFuture<Boolean> attempt) {
        if (cleanup == attempt) {
            cleanup = null;
        }
    }

    /** Applies validated transitions while callers hold the session lock. */
    private void transitionTo(EncounterSessionState next) {
        if (!state.canTransitionTo(next)) {
            throw new IllegalStateException(
                    "Illegal encounter transition: " + state + " -> " + next);
        }
        state = next;
    }
}
