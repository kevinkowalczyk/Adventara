package de.htwsaar.stl.adventara.encounters.infrastructure.service;

import de.htwsaar.stl.adventara.PlatformTaskScheduler;
import de.htwsaar.stl.adventara.TaskHandle;
import de.htwsaar.stl.adventara.encounters.domain.exception.EncounterSpawnException;
import de.htwsaar.stl.adventara.encounters.domain.model.Encounter;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterEnemy;
import de.htwsaar.stl.adventara.encounters.domain.model.EncounterWave;
import de.htwsaar.stl.adventara.encounters.domain.model.session.EncounterSession;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterEntitySpawner;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterService;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStartResult;
import de.htwsaar.stl.adventara.encounters.infrastructure.registry.EncounterRegistry;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Coordinates sessions without accessing Minecraft; a platform adapter owns entity operations.
 */
@Slf4j
@Service
public class EncounterServiceImpl implements EncounterService {

    private final ConcurrentMap<String, EncounterSessionRuntime> sessions =
            new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, EncounterSessionRuntime> entitySessions =
            new ConcurrentHashMap<>();

    private final EncounterRegistry registry;
    private final EncounterEntitySpawner spawner;
    private final PlatformTaskScheduler scheduler;

    public EncounterServiceImpl(
            EncounterRegistry registry,
            EncounterEntitySpawner spawner,
            PlatformTaskScheduler scheduler
    ) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.spawner = Objects.requireNonNull(spawner, "spawner");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public CompletionStage<EncounterStartResult> start(
            UUID playerId,
            String npcId,
            String encounterId
    ) {
        Objects.requireNonNull(playerId, "playerId");
        requireIdentifier(npcId, "npcId");
        requireIdentifier(encounterId, "encounterId");

        Encounter encounter = registry.getAll().get(encounterId);
        if (encounter == null) {
            return CompletableFuture.completedStage(EncounterStartResult.UNKNOWN_ENCOUNTER);
        }

        EncounterSessionRuntime session = new EncounterSessionRuntime(encounter, playerId, npcId);
        if (sessions.putIfAbsent(encounterId, session) != null) {
            return CompletableFuture.completedStage(EncounterStartResult.ALREADY_RUNNING);
        }

        CompletableFuture<EncounterStartResult> result = new CompletableFuture<>();
        spawnInitialWave(session).whenComplete((ignored, failure) ->
                finishStart(session, failure, result));

        scheduleInitialWave(session);
        return result.minimalCompletionStage();
    }

    @Override
    public CompletionStage<Boolean> stop(UUID sessionId) {
        Objects.requireNonNull(sessionId, "sessionId");
        Optional<EncounterSessionRuntime> session = sessions.values().stream()
                .filter(candidate -> candidate.id.equals(sessionId)).findFirst();

        return session
                .map(encounterSessionRuntime ->
                        beginStop(encounterSessionRuntime).minimalCompletionStage())
                .orElseGet(() -> CompletableFuture.completedStage(false));
    }

    @Override
    public Optional<EncounterSession> findSession(String encounterId) {
        return Optional.ofNullable(sessions.get(Objects.requireNonNull(encounterId, "encounterId")))
                .map(EncounterSessionRuntime::snapshot);
    }

    @Override
    public Optional<EncounterSession> findSessionByEntity(UUID entityId) {
        return Optional.ofNullable(entitySessions.get(Objects.requireNonNull(entityId, "entityId")))
                .map(EncounterSessionRuntime::snapshot);
    }

    private CompletionStage<Void> spawnInitialWave(EncounterSessionRuntime session) {
        CompletionStage<Void> spawning = session.delayElapsed;
        for (EncounterEnemy enemy : session.encounter.waves().getFirst().enemies()) {
            for (int count = 0; count < enemy.amount(); count++) {
                spawning = spawning.thenCompose(ignored -> spawnEntity(session, enemy.target()));
            }
        }
        return spawning;
    }

    private CompletionStage<Void> spawnEntity(
            EncounterSessionRuntime session,
            QuestTargetType target
    ) {
        if (session.isStopping()) {
            return CompletableFuture.failedFuture(new CancellationException("Session stopped"));
        }
        try {
            return trackSpawn(session, Objects.requireNonNull(spawner.spawn(
                    session.snapshot(), session.encounter.spawn(), target), "spawn completion"));
        } catch (RuntimeException failure) {
            return trackSpawn(session, CompletableFuture.failedFuture(failure));
        }
    }

    private CompletionStage<Void> trackSpawn(EncounterSessionRuntime session,
                                             CompletionStage<UUID> spawning) {
        return spawning.handle((entityId, failure) -> {
            if (failure != null) {
                Throwable cause = failure;
                while (cause instanceof CompletionException && cause.getCause() != null) {
                    cause = cause.getCause();
                }
                if (cause instanceof EncounterSpawnException partialSpawn) {
                    trackEntity(session, partialSpawn.entityId());
                }
                throw new CompletionException(cause);
            }
            trackEntity(session, Objects.requireNonNull(entityId, "spawned entity ID"));
            return null;
        });
    }

    private void trackEntity(EncounterSessionRuntime session, UUID entityId) {
        session.addEntity(entityId);
        entitySessions.put(entityId, session);
    }

    private void scheduleInitialWave(EncounterSessionRuntime session) {
        EncounterWave wave = session.encounter.waves().getFirst();

        if (wave.delaySeconds() == 0) {
            session.delayElapsed.complete(null);
            return;
        }

        try {
            TaskHandle task = Objects.requireNonNull(
                    scheduler.scheduleAsync(
                            Duration.ofSeconds(wave.delaySeconds()),
                            () -> session.delayElapsed.complete(null)
                    ),
                    "scheduled task"
            );
            if (session.setDelayTask(task)) {
                cancelDelayTask(session, task);
            }
        } catch (RuntimeException failure) {
            session.delayElapsed.completeExceptionally(failure);
        }
    }

    private void finishStart(
            EncounterSessionRuntime session,
            Throwable failure,
            CompletableFuture<EncounterStartResult> result
    ) {
        boolean started = failure == null && session.markRunning();
        boolean aborted = session.isStopping();

        if (started) {
            EncounterSession snapshot = session.snapshot();
            var spawn = session.encounter.spawn();
            log.info("Encounter {} started for player {}: {} entities in {} around X={}, Z={}, "
                            + "radius={} (session {})",
                    session.encounter.id(), snapshot.playerId(), snapshot.entityIds().size(),
                    spawn.world(), spawn.center().x(), spawn.center().z(), spawn.radius(), session.id);
            session.spawningSettled.complete(null);
            result.complete(EncounterStartResult.STARTED);
            return;
        }

        if (failure != null && !aborted) {
            log.warn("Encounter {} failed to start for player {} (session {})",
                    session.encounter.id(), session.snapshot().playerId(), session.id, failure);
        }

        CompletableFuture<Boolean> cleanup = beginStop(session);
        session.spawningSettled.complete(null);
        cleanup.whenComplete((ignored, cleanupFailure) -> {
            if (cleanupFailure != null) {
                result.completeExceptionally(cleanupFailure);
            } else {
                result.complete(aborted
                        ? EncounterStartResult.ABORTED
                        : EncounterStartResult.FAILED
                );
            }
        });
    }

    private CompletableFuture<Boolean> beginStop(EncounterSessionRuntime session) {
        EncounterSessionRuntime.StopOperation operation = session.beginStop();
        // State transition and cleanup ownership are atomic; platform calls stay outside the lock.
        if (operation.startsCleanup()) {
            cleanup(session, operation.completion());
        }
        session.delayElapsed.completeExceptionally(new CancellationException("Session stopped"));
        if (operation.delayTask() != null) {
            cancelDelayTask(session, operation.delayTask());
        }
        return operation.completion();
    }

    private void cancelDelayTask(EncounterSessionRuntime session, TaskHandle task) {
        try {
            task.cancel();
        } catch (RuntimeException failure) {
            // The settled gate already prevents spawning, so cancellation is only advisory.
            log.warn("Cannot cancel delay task for encounter session {}", session.id, failure);
        }
    }

    private void cleanup(EncounterSessionRuntime session, CompletableFuture<Boolean> attempt) {
        session.spawningSettled.thenCompose(ignored -> removeEntities(session))
                .whenComplete((ignored, failure) -> {
                    if (failure == null) {
                        sessions.remove(session.encounter.id(), session);
                        attempt.complete(true);
                    } else {
                        session.allowCleanupRetry(attempt);
                        attempt.completeExceptionally(failure);
                    }
                });
    }

    private CompletionStage<Void> removeEntities(EncounterSessionRuntime session) {
        CompletableFuture<?>[] removals = session.snapshot().entityIds().stream()
                .map(entityId -> removeEntity(session, entityId).toCompletableFuture())
                .toArray(CompletableFuture<?>[]::new);
        return CompletableFuture.allOf(removals);
    }

    private CompletionStage<Void> removeEntity(EncounterSessionRuntime session, UUID entityId) {
        try {
            return Objects.requireNonNull(spawner.remove(entityId), "removal completion")
                    .thenRun(() -> {
                        entitySessions.remove(entityId, session);
                        session.removeEntity(entityId);
                    });
        } catch (RuntimeException failure) {
            return CompletableFuture.failedFuture(failure);
        }
    }

    private static void requireIdentifier(String value, String name) {
        if (Objects.requireNonNull(value, name).isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }
}
