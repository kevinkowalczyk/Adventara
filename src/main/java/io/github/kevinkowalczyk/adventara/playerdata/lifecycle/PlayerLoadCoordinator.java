package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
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
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Keeps asynchronous player-data work from leaking into the wrong login.
 *
 * <h2>Concepts</h2>
 * <ul>
 *   <li><b>Login generation</b> &ndash; every join gets a new, globally increasing number. Work
 *       started for one login carries its {@link Session} and checks it before touching caches.</li>
 *   <li><b>Active</b> &ndash; whether that login is still online. A logout keeps the entry
 *       (inactive) until its data is saved and unloaded, so a rejoin can find it.</li>
 *   <li><b>Cache owner</b> &ndash; the generation whose data is currently in the caches. A new login
 *       becomes owner only when its loaded data is published ({@link #applyLoadedData}); until then
 *       late results of the previous login (e.g. an encounter outcome) still apply to the data
 *       they belong to.</li>
 *   <li><b>Readiness</b> &ndash; {@code LOADING} after join, {@code READY} after the post-load checks,
 *       {@code FAILED} if loading or the checks failed, {@code UNAVAILABLE} after logout.</li>
 * </ul>
 *
 * <h2>Typical sequence</h2>
 * <pre>
 * join     beginSession            generation n, active, LOADING, cache owner still n-1
 *          applyLoadedData         caches published, cache owner n
 *          completePostLoad        unlock checks ran, READY
 * leave    endSessionAndEnqueue    inactive, UNAVAILABLE; save and unload queued
 *          applyIfInactive         caches removed, entry forgotten
 * </pre>
 *
 * <p>All guarded methods check and act inside one per-player map operation, so a concurrent join
 * or leave cannot slip between check and action. Their actions must be short and must not block.
 * Database work belongs in {@link #enqueue}, which runs operations of the same player one after
 * another.</p>
 */
@Component
public class PlayerLoadCoordinator {

    /**
     * Identifies one concrete login of a player.
     *
     * @param player the player owning the login
     * @param generation the unique generation assigned to this login
     */
    public record Session(UUID player, long generation) {
    }

    /**
     * Result of ending a login together with queueing its follow-up work.
     *
     * @param session the login that became inactive
     * @param completion completes with the queued operation
     */
    public record EndedSession<T>(Session session, CompletableFuture<T> completion) {
    }

    /** Mutable per-player state; only changed inside a map operation on the player's entry. */
    private static final class SessionState {
        private final long generation;
        private volatile boolean active;
        /** Generation whose data is currently cached; 0 if no login has published data yet. */
        private volatile long cacheOwner;
        private volatile PlayerDataReadinessState readiness;

        private SessionState(long generation, boolean active) {
            this.generation = generation;
            this.active = active;
            this.readiness = active
                    ? PlayerDataReadinessState.LOADING
                    : PlayerDataReadinessState.UNAVAILABLE;
        }

        private boolean isCurrent(Session session) {
            return active && generation == session.generation();
        }

        private boolean ownsLoadingCache(Session session) {
            return isCurrent(session)
                    && cacheOwner == session.generation()
                    && readiness == PlayerDataReadinessState.LOADING;
        }
    }

    private final Map<UUID, SessionState> sessions = new ConcurrentHashMap<>();
    private final AtomicLong generationCounter = new AtomicLong();
    private final PlayerOperationQueue queue = new PlayerOperationQueue();

    // ------------------------------------------------------------ login lifecycle

    /**
     * Starts a new active login and invalidates every older one of the same player.
     *
     * <p>Running work is not cancelled; its generation checks keep it from publishing. The caches
     * keep their previous owner until this login publishes or adopts its data.</p>
     *
     * @param player the player who joined
     * @return the new login
     */
    public synchronized Session beginSession(UUID player) {
        long generation = generationCounter.incrementAndGet();
        sessions.compute(player, (ignored, previous) -> {
            SessionState next = new SessionState(generation, true);
            next.cacheOwner = previous == null ? 0 : previous.cacheOwner;
            return next;
        });
        return new Session(player, generation);
    }

    /**
     * Marks the player's current login inactive.
     *
     * @param player the player who left
     * @return the login that became inactive; used to unload only if no rejoin happened meanwhile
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
     * Ends the current login and queues its follow-up work in one step.
     *
     * <p>Shares the lock with {@link #beginSession}, so a rejoin either happens before the logout
     * or queues its load behind the logout's work &ndash; never in between.</p>
     *
     * @param player the player who left
     * @param operation the work to queue, e.g. saving and unloading the ended login
     * @return the ended login and the queued work's completion
     */
    public synchronized <T> EndedSession<T> endSessionAndEnqueue(
            UUID player,
            Function<Session, CompletableFuture<T>> operation
    ) {
        Session session = endCurrentSession(player);
        return new EndedSession<>(session, queue.enqueue(player, () -> operation.apply(session)));
    }

    /** Returns whether the generation is still the player's active login. */
    public boolean isStillCurrent(UUID player, long generation) {
        SessionState state = sessions.get(player);
        return state != null && state.active && state.generation == generation;
    }

    /**
     * Captures the active login only after its data has been published.
     *
     * @return the loaded active login, or empty while absent, offline or still loading
     */
    public Optional<Session> currentSession(UUID player) {
        SessionState state = sessions.get(player);
        return state == null || !state.active || state.cacheOwner != state.generation
                ? Optional.empty() : Optional.of(new Session(player, state.generation));
    }

    // ------------------------------------------------------------ guarded cache access

    /**
     * Runs the action only if the session is still the player's active login.
     *
     * @return whether the action ran
     */
    public boolean applyIfCurrent(Session session, Runnable action) {
        return runIf(session.player(), state -> state.isCurrent(session), state -> action.run());
    }

    /**
     * Publishes or adopts cache data for the current login and makes it the cache owner.
     * Results of the previous login can no longer touch the caches afterwards.
     *
     * @return whether the data was published for the still current login
     */
    public boolean applyLoadedData(Session session, Runnable publish) {
        return runIf(session.player(), state -> state.isCurrent(session), state -> {
            publish.run();
            state.cacheOwner = session.generation();
        });
    }

    /**
     * Applies a late result to the login whose data is still cached, even if it is already offline.
     * Never creates or removes an entry.
     *
     * @return whether that login still owned the caches and the action ran
     */
    public boolean applyIfSameSession(Session session, Runnable action) {
        return runIf(session.player(), state -> state.cacheOwner == session.generation(),
                state -> action.run());
    }

    // ------------------------------------------------------------ readiness

    /**
     * Reads readiness of the player's latest login; never touches caches or the database.
     *
     * @return the latest generation and its readiness, or generation 0 and {@code UNAVAILABLE}
     *         if the player never joined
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
     * Marks the exact active login failed while it is still loading. A ready login cannot be
     * downgraded and a stale callback cannot touch a newer login.
     *
     * @return whether readiness changed from {@code LOADING} to {@code FAILED}
     */
    public boolean markFailed(Session session) {
        Objects.requireNonNull(session, "session");
        return runIf(session.player(),
                state -> state.isCurrent(session) && state.readiness == PlayerDataReadinessState.LOADING,
                state -> state.readiness = PlayerDataReadinessState.FAILED);
    }

    /**
     * Runs the post-load unlock checks for the loading login that owns the caches and marks it
     * {@code READY} on success.
     *
     * <p>The caller must already run in the player's context; the action must be short. Readiness
     * stays {@code LOADING} while it runs. If it throws, the exception propagates and the login
     * stays loading, so the caller can mark it failed.</p>
     *
     * @return whether the checks ran and the login became {@code READY}
     */
    public boolean completePostLoad(Session session, Runnable checks) {
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(checks, "checks");
        AtomicBoolean completed = new AtomicBoolean();
        runIf(session.player(), state -> state.ownsLoadingCache(session), state -> {
            checks.run();
            if (sessions.get(session.player()) == state && state.ownsLoadingCache(session)) {
                state.readiness = PlayerDataReadinessState.READY;
                completed.set(true);
            }
        });
        return completed.get();
    }

    // ------------------------------------------------------------ unloading offline players

    /**
     * Unloads an offline player's caches if the condition still allows it, then forgets the entry.
     * A rejected condition keeps the entry so a later save can retry.
     *
     * @param condition short in-memory check, e.g. "no unsaved changes"
     * @return whether the cleanup ran
     */
    public boolean applyIfInactive(UUID player, BooleanSupplier condition, Runnable cleanup) {
        return runAndForgetIf(player, state -> !state.active && condition.getAsBoolean(), cleanup);
    }

    /**
     * Like {@link #applyIfInactive(UUID, BooleanSupplier, Runnable)}, but only for the exact login
     * that ended; a rejoin in between prevents the cleanup.
     */
    public boolean applyIfInactive(Session session, BooleanSupplier condition, Runnable cleanup) {
        return runAndForgetIf(session.player(),
                state -> !state.active && state.generation == session.generation()
                        && condition.getAsBoolean(),
                cleanup);
    }

    // ------------------------------------------------------------ operation queue

    /**
     * Appends asynchronous work to the player's queue; it starts after the player's previous
     * operation finished, regardless of that operation's outcome.
     *
     * @return the operation's own result or failure
     */
    public <T> CompletableFuture<T> enqueue(UUID player, Supplier<CompletableFuture<T>> operation) {
        return queue.enqueue(player, operation);
    }

    // ------------------------------------------------------------ helpers

    /** Checks and acts atomically on the player's entry; keeps the entry. */
    private boolean runIf(UUID player, Predicate<SessionState> guard, Consumer<SessionState> action) {
        AtomicBoolean ran = new AtomicBoolean();
        sessions.computeIfPresent(player, (ignored, state) -> {
            if (guard.test(state)) {
                action.accept(state);
                ran.set(true);
            }
            return state;
        });
        return ran.get();
    }

    /** Checks and acts atomically on the player's entry; removes the entry if the action ran. */
    private boolean runAndForgetIf(UUID player, Predicate<SessionState> guard, Runnable action) {
        AtomicBoolean ran = new AtomicBoolean();
        sessions.computeIfPresent(player, (ignored, state) -> {
            if (!guard.test(state)) {
                return state;
            }
            action.run();
            ran.set(true);
            return null;
        });
        return ran.get();
    }
}
