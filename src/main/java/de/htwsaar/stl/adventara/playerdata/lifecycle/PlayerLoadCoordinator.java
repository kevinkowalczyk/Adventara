package de.htwsaar.stl.adventara.playerdata.lifecycle;

import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadiness;
import de.htwsaar.stl.adventara.playerdata.domain.model.PlayerDataReadinessState;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Coordinates the asynchronous persistence lifecycle of player data.
 *
 * <p>Every login receives a monotonically increasing session generation. A
 * result produced for an older generation may finish, but it is not allowed to
 * publish loaded data or run post-load work for a newer login. Terminal outcomes
 * can still update their original cached data while a queued logout save is
 * pending. Cache ownership changes only when the new login publishes or adopts
 * its data through {@link #applyLoadedData(Session, Runnable)}.</p>
 *
 * <p>Load, autosave and unload operations are additionally placed in a
 * per-player queue. Operations for the same player therefore run in submission
 * order, while operations for different players have independent queues. A
 * failed operation does not prevent a later operation, such as an autosave
 * retry, from running.</p>
 *
 * <p>The coordinator does not perform database or cache work itself. Callers
 * provide that work through {@link #enqueue(UUID, Supplier)},
 * {@link #applyIfCurrent(Session, Runnable)} or one of the inactive-session
 * helpers.</p>
 */
@Component
public class PlayerLoadCoordinator {

    /**
     * Identifies one concrete login lifecycle of a player.
     *
     * @param player the player owning the session
     * @param generation the unique generation assigned to this login
     */
    public record Session(UUID player, long generation) {
    }

    private static final class SessionState {
        private final long generation;
        private volatile boolean active;
        private volatile long cacheGeneration;
        private volatile PlayerDataReadinessState readiness;

        private SessionState(long generation, boolean active) {
            this.generation = generation;
            this.active = active;
            this.readiness = active
                    ? PlayerDataReadinessState.LOADING
                    : PlayerDataReadinessState.UNAVAILABLE;
        }
    }

    private final Map<UUID, SessionState> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, CompletableFuture<Void>> operationTails = new ConcurrentHashMap<>();
    private final AtomicLong generationCounter = new AtomicLong();

    /**
     * Starts a new active session and invalidates every older session for the
     * same player.
     *
     * <p>Already running work is not cancelled. Its generation checks will
     * prevent it from publishing stale loads. Cached data retains its previous
     * owner until the queued load publishes or adopts the next generation.</p>
     *
     * @param player the player who logged in
     * @return the newly created active session
     */
    public synchronized Session beginSession(UUID player) {
        long generation = generationCounter.incrementAndGet();
        sessions.compute(player, (ignored, previous) -> {
            SessionState next = new SessionState(generation, true);
            next.cacheGeneration = previous == null ? 0 : previous.cacheGeneration;
            return next;
        });
        return new Session(player, generation);
    }

    /**
     * Reads readiness for the player's current login generation.
     *
     * <p>This synchronous in-memory query may run on any thread. An absent or inactive session
     * returns {@code UNAVAILABLE}; no database or cache operation is performed.</p>
     *
     * @param player the player whose readiness is read
     * @return readiness associated with the latest session generation, or generation zero and
     *         {@code UNAVAILABLE} when no session has been created for the player
     * @throws NullPointerException if the player is {@code null}
     */
    public PlayerDataReadiness getReadiness(UUID player) {
        Objects.requireNonNull(player, "player");
        AtomicReference<PlayerDataReadiness> snapshot = new AtomicReference<>();
        sessions.computeIfPresent(player, (ignored, state) -> {
            PlayerDataReadinessState readiness = state.active
                    ? state.readiness
                    : PlayerDataReadinessState.UNAVAILABLE;
            snapshot.set(new PlayerDataReadiness(state.generation, readiness));
            return state;
        });
        PlayerDataReadiness result = snapshot.get();
        return result == null
                ? new PlayerDataReadiness(0, PlayerDataReadinessState.UNAVAILABLE)
                : result;
    }

    /**
     * Marks the exact active generation failed while it is still loading.
     *
     * <p>Failure may be recorded before cache adoption. A completed generation cannot be
     * downgraded, and a stale callback cannot change readiness after a rejoin.</p>
     *
     * @param session the login generation whose readiness should change
     * @return whether this generation changed from {@code LOADING} to {@code FAILED}
     * @throws NullPointerException if the session is {@code null}
     */
    public boolean markFailed(Session session) {
        Objects.requireNonNull(session, "session");
        AtomicBoolean transitioned = new AtomicBoolean();
        sessions.computeIfPresent(session.player(), (ignored, state) -> {
            if (state.active
                    && state.generation == session.generation()
                    && state.readiness == PlayerDataReadinessState.LOADING) {
                state.readiness = PlayerDataReadinessState.FAILED;
                transitioned.set(true);
            }
            return state;
        });
        return transitioned.get();
    }

    /**
     * Runs the post-load unlock checks for the exact loading generation and marks it ready on
     * success.
     *
     * <p>The generation, cache ownership and loading state are checked in one per-player map
     * operation, matching the coordinator's existing lifecycle guards. The caller must first
     * establish the player's execution context. The action must be short and nonblocking, and
     * must not change the session lifecycle. Readiness remains {@code LOADING} while it runs. If
     * it throws, the exception propagates and the original session remains loading so the caller
     * can mark that same generation failed.</p>
     *
     * @param session the generation whose post-load checks should run
     * @param action the synchronous, nonblocking campaign and quest unlock checks
     * @return whether the action ran for the current generation and readiness became {@code READY}
     * @throws NullPointerException if the session or action is {@code null}
     * @throws RuntimeException if the post-load action fails
     */
    public boolean completePostLoad(Session session, Runnable action) {
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(action, "action");
        AtomicBoolean completed = new AtomicBoolean();
        sessions.computeIfPresent(session.player(), (ignored, state) -> {
            if (!ownsLoadingCache(state, session)) {
                return state;
            }
            action.run();
            if (sessions.get(session.player()) == state && ownsLoadingCache(state, session)) {
                state.readiness = PlayerDataReadinessState.READY;
                completed.set(true);
            }
            return state;
        });
        return completed.get();
    }

    /** Checks whether the session still owns the active, adopted cache while loading. */
    private boolean ownsLoadingCache(SessionState state, Session session) {
        return state.active
                && state.generation == session.generation()
                && state.cacheGeneration == session.generation()
                && state.readiness == PlayerDataReadinessState.LOADING;
    }

    /**
     * Captures the active login only after its cached data has been published.
     *
     * @param player the player whose login is captured
     * @return the loaded active login, or empty while absent, offline or still loading
     */
    public Optional<Session> currentSession(UUID player) {
        SessionState state = sessions.get(player);
        return state == null || !state.active || state.cacheGeneration != state.generation
                ? Optional.empty() : Optional.of(new Session(player, state.generation));
    }

    /**
     * Applies a terminal result to the login that still owns the cached data.
     * Unlike inactive cleanup, this operation never removes or creates a login entry.
     *
     * @param session the login that owns the result
     * @param action the nonblocking cache action, performed under the generation guard
     * @return whether the originating cache generation still existed and the action ran
     */
    public boolean applyIfSameSession(Session session, Runnable action) {
        AtomicBoolean applied = new AtomicBoolean();
        sessions.computeIfPresent(session.player(), (ignored, state) -> {
            if (state.cacheGeneration == session.generation()) {
                action.run();
                applied.set(true);
            }
            return state;
        });
        return applied.get();
    }

    /**
     * Publishes or adopts cache data for a current login after preceding queued saves finish.
     * Previous login outcomes cannot touch these caches after this atomic adoption.
     *
     * @param session the login receiving the loaded or retained cache data
     * @param action the nonblocking cache publication action
     * @return whether publication and cache ownership adoption succeeded
     */
    public boolean applyLoadedData(Session session, Runnable action) {
        return applyIfCurrent(session, () -> {
            action.run();
            sessions.get(session.player()).cacheGeneration = session.generation();
        });
    }

    /**
     * Marks the player's current session as inactive.
     *
     * <p>The returned session token is used by the unload operation to remove
     * caches only if no rejoin has created a newer session in the meantime.</p>
     *
     * @param player the player who logged out
     * @return the session that became inactive
     */
    public Session endCurrentSession(UUID player) {
        SessionState state = sessions.compute(player, (ignored, current) -> {
            if (current == null) {
                return new SessionState(generationCounter.incrementAndGet(), false);
            }
            current.active = false;
            current.readiness = PlayerDataReadinessState.UNAVAILABLE;
            return current;
        });
        return new Session(player, state.generation);
    }

    /**
     * Applies an action atomically only when the supplied session is still the
     * player's current active session.
     *
     * <p>The validation and action are executed as one map operation, so a
     * concurrent rejoin cannot occur between the generation check and the
     * cache update.</p>
     *
     * @param session the session for which the action was prepared
     * @param action the cache or post-load action to apply
     * @return {@code true} if the action was applied
     */
    public boolean applyIfCurrent(Session session, Runnable action) {
        AtomicBoolean applied = new AtomicBoolean();
        sessions.computeIfPresent(session.player(), (ignored, state) -> {
            if (!state.active || state.generation != session.generation()) {
                return state;
            }
            action.run();
            applied.set(true);
            return state;
        });
        return applied.get();
    }

    /**
     * Applies cleanup only if the player currently has an inactive session.
     *
     * <p>This variant is used after a successful autosave retry. When cleanup
     * succeeds, the inactive session entry is removed as part of the same
     * atomic operation.</p>
     *
     * @param player the player whose offline caches should be cleaned up
     * @param action the cache cleanup action
     * @return {@code true} if the player was inactive and cleanup ran
     */
    public boolean applyIfInactive(UUID player, Runnable action) {
        return applyIfInactive(player, () -> true, action);
    }

    /**
     * Cleans an inactive player's caches only if the in-memory condition still permits it.
     * A rejected condition retains the inactive session for later save retries.
     *
     * @param player the player whose inactive session should be checked
     * @param condition a nonblocking cache check executed under the session guard
     * @param action the cleanup to run when the condition succeeds
     * @return whether cleanup ran
     */
    public boolean applyIfInactive(UUID player, BooleanSupplier condition, Runnable action) {
        AtomicBoolean applied = new AtomicBoolean();
        sessions.computeIfPresent(player, (ignored, state) -> {
            if (state.active || !condition.getAsBoolean()) {
                return state;
            }
            action.run();
            applied.set(true);
            return null;
        });
        return applied.get();
    }

    /**
     * Applies cleanup only if the exact supplied session is still inactive.
     *
     * <p>A newer login changes the generation and therefore prevents an older
     * unload operation from removing the new session's caches. A successful
     * cleanup also removes the inactive session entry.</p>
     *
     * @param session the session captured when logout began
     * @param action the cache cleanup action
     * @return {@code true} if the exact inactive session was cleaned up
     */
    public boolean applyIfInactive(Session session, Runnable action) {
        return applyIfInactive(session, () -> true, action);
    }

    /**
     * Conditionally cleans the exact inactive login while preserving retryable dirty data.
     *
     * @param session the login captured when logout began
     * @param condition a nonblocking cache check executed under the generation guard
     * @param action the cache cleanup to run if both guards permit it
     * @return whether cleanup ran
     */
    public boolean applyIfInactive(Session session, BooleanSupplier condition, Runnable action) {
        AtomicBoolean applied = new AtomicBoolean();
        sessions.computeIfPresent(session.player(), (ignored, state) -> {
            if (state.active || state.generation != session.generation()
                    || !condition.getAsBoolean()) {
                return state;
            }
            action.run();
            applied.set(true);
            return null;
        });
        return applied.get();
    }

    /**
     * Appends an asynchronous operation to the player's queue.
     *
     * <p>The supplied action is invoked only after the previous operation for
     * that player has completed. Previous failures are deliberately consumed
     * for queue progression, while the failing operation's own returned future
     * still completes exceptionally. Synchronous exceptions thrown while
     * creating the operation are converted into failed futures.</p>
     *
     * @param player the player whose queue should receive the operation
     * @param action creates the future representing the actual operation
     * @param <T> the operation result type
     * @return a future that preserves the operation's result or failure
     */
    public <T> CompletableFuture<T> enqueue(
            UUID player,
            Supplier<CompletableFuture<T>> action
    ) {
        CompletableFuture<Void> submitted = new CompletableFuture<>();
        CompletableFuture<T> operation;
        synchronized (this) {
            CompletableFuture<Void> previous = operationTails.getOrDefault(
                    player, CompletableFuture.completedFuture(null));
            // Keep queue bookkeeping atomic, but never invoke potentially blocking work here.
            operation = previous.handle((ignored, failure) -> null)
                    .thenCombine(submitted, (previousResult, submission) -> null)
                    .thenCompose(ignored -> invoke(action));
            CompletableFuture<Void> tail = operation.handle((ignored, failure) -> null);
            operationTails.put(player, tail);
            tail.whenComplete((ignored, failure) -> removeTail(player, tail));
        }
        submitted.complete(null);
        return operation;
    }

    /**
     * Checks whether a generation still identifies the player's active
     * session.
     *
     * @param player the player to inspect
     * @param generation the generation produced for a previous login
     * @return {@code true} only for the current active generation
     */
    public boolean isStillCurrent(UUID player, long generation) {
        SessionState state = sessions.get(player);
        return state != null && state.active && state.generation == generation;
    }

    private synchronized void removeTail(UUID player, CompletableFuture<Void> tail) {
        operationTails.remove(player, tail);
    }

    private <T> CompletableFuture<T> invoke(Supplier<CompletableFuture<T>> action) {
        try {
            return action.get();
        } catch (Throwable throwable) {
            return CompletableFuture.failedFuture(throwable);
        }
    }
}
