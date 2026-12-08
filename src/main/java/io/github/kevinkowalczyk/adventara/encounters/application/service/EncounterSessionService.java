package io.github.kevinkowalczyk.adventara.encounters.application.service;

import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.encounters.application.port.EncounterDefinitionSource;
import io.github.kevinkowalczyk.adventara.encounters.application.port.EncounterEntitySpawner;
import io.github.kevinkowalczyk.adventara.encounters.application.port.EncounterOutcomePublisher;
import io.github.kevinkowalczyk.adventara.encounters.application.port.EncounterStartFeedback;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionControl;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionQuery;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterSessionTermination;
import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterStartUseCase;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSessionState;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterFinishedEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.events.EncounterSessionLifecycleEvent;
import io.github.kevinkowalczyk.adventara.encounters.domain.exception.EncounterSpawnException;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.Encounter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterEnemy;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterOutcome;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.session.EncounterSession;
import io.github.kevinkowalczyk.adventara.encounters.application.model.EncounterStartResult;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.shared.application.port.DomainEventPublisher;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Stream;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Coordinates sessions without accessing Minecraft; a platform adapter owns entity operations.
 */
@Slf4j
@Service
public class EncounterSessionService implements EncounterStartUseCase, EncounterSessionControl,
        EncounterSessionQuery, EncounterSessionTermination {

    private final ConcurrentMap<String, EncounterSessionRuntime> sessions =
            new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, EncounterSessionRuntime> entitySessions =
            new ConcurrentHashMap<>();

    private final ConcurrentMap<UUID, EncounterSessionRuntime> pendingOutcomes =
            new ConcurrentHashMap<>();

    private final Object lifecycleLock = new Object();
    private boolean shuttingDown;

    private final EncounterDefinitionSource registry;
    private final EncounterEntitySpawner spawner;
    private final PlatformTaskScheduler scheduler;
    private final DomainEventPublisher events;
    private final PlayerLoadCoordinator playerLoads;
    private final EncounterOutcomePublisher outcomes;
    private final EncounterStartFeedback feedback;

    public EncounterSessionService(
            EncounterDefinitionSource registry,
            EncounterEntitySpawner spawner,
            PlatformTaskScheduler scheduler,
            DomainEventPublisher events,
            PlayerLoadCoordinator playerLoads,
            EncounterOutcomePublisher outcomes,
            EncounterStartFeedback feedback
    ) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.spawner = Objects.requireNonNull(spawner, "spawner");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.events = Objects.requireNonNull(events, "events");
        this.playerLoads = Objects.requireNonNull(playerLoads, "playerLoads");
        this.outcomes = Objects.requireNonNull(outcomes, "outcomes");
        this.feedback = Objects.requireNonNull(feedback, "feedback");
    }

    /** Starts nonblocking fallback cleanup; explicit shutdown persistence awaits results first. */
    @PreDestroy
    public void shutdown() {
        shutdownSessions().whenComplete((ignored, failure) -> {
            if (failure != null) {
                log.error("Cannot apply encounter outcomes during shutdown", failure);
            }
        });
    }

    @Override
    public CompletionStage<Void> shutdownSessions() {
        List<EncounterSessionRuntime> activeSessions;
        synchronized (lifecycleLock) {
            shuttingDown = true;
            activeSessions = allAttempts();
        }
        return stopAttempts(activeSessions);
    }

    @Override
    public CompletionStage<Void> stopForPlayer(UUID playerId, long playerGeneration) {
        Objects.requireNonNull(playerId, "playerId");
        List<EncounterSessionRuntime> attempts;
        synchronized (lifecycleLock) {
            attempts = allAttempts().stream()
                    .filter(session -> session.playerGeneration == playerGeneration
                            && session.snapshot().playerId().equals(playerId)).toList();
        }
        return stopAttempts(attempts);
    }

    /** Includes released sessions awaiting result delivery and retained cleanup reservations. */
    private List<EncounterSessionRuntime> allAttempts() {
        return Stream.concat(sessions.values().stream(),
                pendingOutcomes.values().stream()).distinct().toList();
    }

    /** Declares failures now and waits for result application, never for entity removals. */
    private CompletionStage<Void> stopAttempts(List<EncounterSessionRuntime> attempts) {
        attempts.forEach(session -> beginStop(session).whenComplete((removed, failure) -> {
            if (failure != null) {
                log.error("Cannot clean up encounter {} (session {})",
                        session.encounter.id(), session.id, failure);
            }
        }));
        return CompletableFuture.allOf(attempts.stream().map(session -> session.outcomeApplied)
                .toArray(CompletableFuture<?>[]::new)).minimalCompletionStage();
    }

    @Override
    public CompletionStage<EncounterStartResult> start(
            UUID playerId,
            NpcId npcId,
            String encounterId
    ) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(npcId, "npcId");
        requireIdentifier(encounterId, "encounterId");

        Encounter encounter = registry.getAll().get(encounterId);
        if (encounter == null) {
            return CompletableFuture.completedStage(EncounterStartResult.UNKNOWN_ENCOUNTER);
        }

        Optional<PlayerLoadCoordinator.Session> login = playerLoads.currentSession(playerId);
        if (login.isEmpty()) {
            return CompletableFuture.completedStage(EncounterStartResult.FAILED);
        }
        EncounterSessionRuntime session = new EncounterSessionRuntime(
                encounter, playerId, npcId, login.get().generation());
        EncounterStartResult[] rejection = new EncounterStartResult[1];
        boolean current = playerLoads.applyIfCurrent(login.get(), () -> {
            synchronized (lifecycleLock) {
                if (shuttingDown) {
                    rejection[0] = EncounterStartResult.ABORTED;
                } else if (sessions.putIfAbsent(encounterId, session) != null) {
                    rejection[0] = EncounterStartResult.ALREADY_RUNNING;
                } else {
                    pendingOutcomes.put(session.id, session);
                    session.outcomeApplied.whenComplete((ignored, failure) ->
                            pendingOutcomes.remove(session.id, session));
                }
            }
        });
        if (!current || rejection[0] != null) {
            return CompletableFuture.completedStage(current
                    ? rejection[0] : EncounterStartResult.FAILED);
        }

        return startWave(session, session.wave());
    }

    @Override
    public void requestStart(UUID playerId, NpcId npcId, String encounterId) {
        try {
            start(playerId, npcId, encounterId).whenComplete((result, failure) -> {
                if (failure != null) {
                    reportStartFailure(playerId, npcId, encounterId, failure);
                } else {
                    feedback.send(playerId, result);
                }
            });
        } catch (RuntimeException failure) {
            reportStartFailure(playerId, npcId, encounterId, failure);
        }
    }

    private void reportStartFailure(UUID playerId, NpcId npcId, String encounterId,
                                    Throwable failure) {
        log.error("Cannot start encounter {} for player {} via NPC {}",
                encounterId, playerId, npcId, failure);
        feedback.send(playerId, EncounterStartResult.FAILED);
    }

    @Override
    public void enemyRemoved(UUID entityId, String cause) {
        findSessionByEntity(entityId)
                .filter(session -> session.state() != EncounterSessionState.STOPPING)
                .ifPresent(session -> {
                    log.warn("Encounter {} interrupted: enemy {} removed ({})",
                            session.encounterId(), entityId, cause);
                    stop(session.id()).whenComplete((ignored, failure) -> {
                        if (failure != null) {
                            log.error("Cannot clean up interrupted encounter {}",
                                    session.encounterId(), failure);
                        }
                        feedback.send(session.playerId(), EncounterStartResult.ABORTED);
                    });
                });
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

    @Override
    public void enemyDefeated(UUID entityId) {
        EncounterSessionRuntime session = entitySessions.remove(
                Objects.requireNonNull(entityId, "entityId"));
        if (session != null) {
            session.removeEntity(entityId);
            advanceIfCleared(session);
        }
    }

    @Override
    public List<EncounterSession> findSessionsForPlayer(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return sessions.values().stream().map(EncounterSessionRuntime::snapshot)
                .filter(session -> session.playerId().equals(playerId)).toList();
    }

    /** Wires completion before notifying observers, so a reservation can safely be stopped. */
    private CompletionStage<EncounterStartResult> startWave(
            EncounterSessionRuntime session,
            EncounterWaveRuntime wave
    ) {
        CompletableFuture<EncounterStartResult> result = new CompletableFuture<>();
        spawnWave(session, wave).whenComplete((ignored, failure) ->
                finishWave(session, wave, failure, result));
        if (wave.index == 0) {
            publishLifecycle(session, EncounterSessionLifecycleEvent.Type.RESERVED);
        }
        scheduleWave(session, wave);
        return result.minimalCompletionStage();
    }

    /** Spawns enemies sequentially after the delay; a failure prevents further spawns. */
    private CompletionStage<Void> spawnWave(EncounterSessionRuntime session,
                                            EncounterWaveRuntime wave) {
        CompletionStage<Void> spawning = wave.delayElapsed;
        for (EncounterEnemy enemy : wave.definition.enemies()) {
            for (int count = 0; count < enemy.amount(); count++) {
                spawning = spawning.thenCompose(ignored -> spawnEntity(session, enemy.target()));
            }
        }
        return spawning;
    }

    /** Claims the next wave once, or releases the session after its final wave is cleared. */
    private void advanceIfCleared(EncounterSessionRuntime session) {
        EncounterWaveRuntime nextWave = session.claimNextWaveIfCleared();
        if (nextWave != null) {
            startWave(session, nextWave).whenComplete((ignored, failure) -> {
                if (failure != null) {
                    log.error("Cannot clean up failed encounter {} (session {})",
                            session.encounter.id(), session.id, failure);
                }
            });
        } else {
            beginStop(session, EncounterOutcome.COMPLETED);
        }
    }

    /** Skips stopped sessions and turns adapter failures into tracked asynchronous outcomes. */
    private CompletionStage<Void> spawnEntity(
            EncounterSessionRuntime session,
            EnemyKey target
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

    /** Tracks successful and retained partial spawns so cleanup can account for every entity. */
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

    /** Records entity ownership in both the session and the reverse lookup. */
    private void trackEntity(EncounterSessionRuntime session, UUID entityId) {
        session.addEntity(entityId);
        entitySessions.put(entityId, session);
    }

    /** Releases the wave delay gate and cancels scheduled tasks that no longer belong to it. */
    private void scheduleWave(EncounterSessionRuntime session, EncounterWaveRuntime wave) {
        Runnable startSpawning = () -> {
            if (session.beginSpawning(wave)) {
                wave.delayElapsed.complete(null);
            }
        };
        if (wave.definition.delaySeconds() == 0) {
            startSpawning.run();
            return;
        }
        try {
            TaskHandle task = Objects.requireNonNull(scheduler.scheduleAsync(
                    Duration.ofSeconds(wave.definition.delaySeconds()), startSpawning),
                    "scheduled task");
            if (session.setDelayTask(wave, task)) {
                cancelDelayTask(session, task);
            }
        } catch (RuntimeException failure) {
            wave.delayElapsed.completeExceptionally(failure);
        }
    }

    /** Settles every wave consistently; failed or cancelled spawning first waits for cleanup. */
    private void finishWave(
            EncounterSessionRuntime session,
            EncounterWaveRuntime wave,
            Throwable failure,
            CompletableFuture<EncounterStartResult> result
    ) {
        boolean started = failure == null && session.markRunning(wave);
        boolean aborted = session.isStopping();

        if (started) {
            if (wave.index == 0) {
                logEncounterStart(session);
                if (!scheduleTimeout(session)) {
                    CompletableFuture<Boolean> cleanup = beginStop(session);
                    wave.spawningSettled.complete(null);
                    cleanup.whenComplete((ignored, cleanupFailure) -> {
                        if (cleanupFailure == null) {
                            result.complete(EncounterStartResult.FAILED);
                        } else {
                            result.completeExceptionally(cleanupFailure);
                        }
                    });
                    return;
                }
            }
            wave.spawningSettled.complete(null);
            result.complete(EncounterStartResult.STARTED);
            advanceIfCleared(session);
            return;
        }

        if (failure != null && !aborted) {
            log.warn("Cannot spawn wave {} of encounter {} for player {} (session {})",
                    wave.index + 1, session.encounter.id(), session.snapshot().playerId(),
                    session.id, failure);
        }

        CompletableFuture<Boolean> cleanup = beginStop(session);
        wave.spawningSettled.complete(null);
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

    /** Starts one timeout for the entire attempt after the first wave commits successfully. */
    private boolean scheduleTimeout(EncounterSessionRuntime session) {
        try {
            TaskHandle task = Objects.requireNonNull(scheduler.scheduleAsync(
                    Duration.ofSeconds(session.encounter.timeoutSeconds()),
                    () -> beginStop(session)),
                    "timeout task");
            if (session.setTimeoutTask(task)) {
                cancelDelayTask(session, task);
            }
            return true;
        } catch (RuntimeException failure) {
            log.error("Cannot schedule timeout for encounter session {}", session.id, failure);
            return false;
        }
    }

    /** Logs the initial spawn result with the configured area for server-side diagnostics. */
    private void logEncounterStart(EncounterSessionRuntime session) {
        EncounterSession snapshot = session.snapshot();
        var spawn = session.encounter.spawn();
        log.info("Encounter {} started for player {}: {} entities in {} around X={}, Z={}, "
                        + "radius={} (session {})",
                session.encounter.id(), snapshot.playerId(), snapshot.entityIds().size(),
                spawn.world(), spawn.center().x(), spawn.center().z(), spawn.radius(), session.id);
    }

    /** Claims shared cleanup, closes the delay gate and cancels pending spawning delays. */
    private CompletableFuture<Boolean> beginStop(EncounterSessionRuntime session) {
        return beginStop(session, EncounterOutcome.FAILED);
    }

    /** Claims the terminal result and cleanup atomically; platform calls remain outside locks. */
    private CompletableFuture<Boolean> beginStop(
            EncounterSessionRuntime session, EncounterOutcome requestedOutcome) {
        EncounterSessionRuntime.StopOperation operation = session.beginStop(requestedOutcome);
        if (operation == null) {
            return CompletableFuture.completedFuture(false);
        }
        if (operation.firstStop()) {
            publishOutcome(session, operation.outcome());
        }
        // State transition and cleanup ownership are atomic; platform calls stay outside the lock.
        if (operation.startsCleanup()) {
            cleanup(session, operation.wave(), operation.completion());
        }
        operation.wave().delayElapsed.completeExceptionally(
                new CancellationException("Session stopped"));
        if (operation.delayTask() != null) {
            cancelDelayTask(session, operation.delayTask());
        }
        if (operation.timeoutTask() != null) {
            cancelDelayTask(session, operation.timeoutTask());
        }
        return operation.completion();
    }

    /** Acknowledges rolled-back starts immediately, or publishes the once-only terminal result. */
    private void publishOutcome(EncounterSessionRuntime session, EncounterOutcome outcome) {
        if (outcome == null) {
            session.outcomeApplied.complete(null);
            return;
        }
        EncounterSession snapshot = session.snapshot();
        try {
            outcomes.publish(new EncounterFinishedEvent(session.id, snapshot.playerId(),
                    session.encounter.id(), session.playerGeneration, outcome))
                    .whenComplete((ignored, failure) -> {
                        if (failure == null) {
                            session.outcomeApplied.complete(null);
                        } else {
                            log.error("Cannot apply encounter result for session {}",
                                    session.id, failure);
                            session.outcomeApplied.completeExceptionally(failure);
                        }
                    });
        } catch (RuntimeException failure) {
            session.outcomeApplied.completeExceptionally(failure);
            log.error("Cannot publish encounter result for session {}", session.id, failure);
        }
    }

    /** Attempts scheduler cancellation; a closed delay gate still prevents further spawning. */
    private void cancelDelayTask(EncounterSessionRuntime session, TaskHandle task) {
        try {
            task.cancel();
        } catch (RuntimeException failure) {
            // The settled gate already prevents spawning, so cancellation is only advisory.
            log.warn("Cannot cancel delay task for encounter session {}", session.id, failure);
        }
    }

    /**
     * Waits for in-flight spawning and releases the reservation only after all removals
     * succeed.
     */
    private void cleanup(EncounterSessionRuntime session, EncounterWaveRuntime wave,
                         CompletableFuture<Boolean> attempt) {
        wave.spawningSettled.thenCompose(ignored -> removeEntities(session))
                .whenComplete((ignored, failure) -> {
                    if (failure == null) {
                        if (sessions.remove(session.encounter.id(), session)) {
                            publishLifecycle(session, EncounterSessionLifecycleEvent.Type.RELEASED);
                        }
                        attempt.complete(true);
                    } else {
                        session.allowCleanupRetry(attempt);
                        attempt.completeExceptionally(failure);
                    }
                });
    }

    /** Attempts every tracked removal and waits for all outcomes, including failed removals. */
    private CompletionStage<Void> removeEntities(EncounterSessionRuntime session) {
        CompletableFuture<?>[] removals = session.snapshot().entityIds().stream()
                .map(entityId -> removeEntity(session, entityId).toCompletableFuture())
                .toArray(CompletableFuture<?>[]::new);
        return CompletableFuture.allOf(removals);
    }

    /** Clears ownership after confirmed removal; failures remain tracked for a cleanup retry. */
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

    /** Rejects missing or blank identifiers before a session can be reserved. */
    private static void requireIdentifier(String value, String name) {
        if (Objects.requireNonNull(value, name).isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
    }

    /** Notifies observers outside session locks without allowing them to disrupt cleanup. */
    private void publishLifecycle(
            EncounterSessionRuntime session,
            EncounterSessionLifecycleEvent.Type type
    ) {
        try {
            events.publish(new EncounterSessionLifecycleEvent(session.snapshot(), type));
        } catch (RuntimeException failure) {
            log.error("Cannot publish {} for encounter session {}", type, session.id, failure);
        }
    }
}
