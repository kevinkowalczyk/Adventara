package de.htwsaar.stl.adventara.encounters.infrastructure.service;

import de.htwsaar.stl.adventara.TaskHandle;
import de.htwsaar.stl.adventara.encounters.domain.model.Encounter;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSession;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSessionState;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** Serializes session bookkeeping; platform calls and future completion happen outside its lock. */
final class EncounterSessionRuntime {

    final Encounter encounter;
    final UUID id = UUID.randomUUID();
    final CompletableFuture<Void> delayElapsed = new CompletableFuture<>();
    final CompletableFuture<Void> spawningSettled = new CompletableFuture<>();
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
    }

    synchronized EncounterSession snapshot() {
        return new EncounterSession(id, playerId, npcId, encounter.id(), state, entities);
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

    synchronized boolean setDelayTask(TaskHandle handle) {
        delayTask = handle;
        return isStopping();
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
        return new StopOperation(delayTask, cleanup, startsCleanup);
    }

    record StopOperation(
            TaskHandle delayTask,
            CompletableFuture<Boolean> completion,
            boolean startsCleanup
    ) {}

    synchronized void allowCleanupRetry(CompletableFuture<Boolean> attempt) {
        if (cleanup == attempt) {
            cleanup = null;
        }
    }
}
