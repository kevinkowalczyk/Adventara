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
 *   <li><b>Login generation</b> &ndash; every login attempt gets a new, globally increasing number.
 *       Work started for one login carries its {@link Session} and checks it before touching
 *       caches.</li>
 *   <li><b>Presence</b> &ndash; where that login stands:
 *       <ul>
 *         <li>{@link Presence#PENDING PENDING}: the server accepted the connection and the data is
 *             being loaded during pre-login; the player is not in the world yet.</li>
 *         <li>{@link Presence#ONLINE ONLINE}: the player joined the world.</li>
 *         <li>{@link Presence#OFFLINE OFFLINE}: the player left, or the pending login was given
 *             up. The entry stays until its data is saved and unloaded, so a rejoin can find it.</li>
 *       </ul>
 *       A login is <em>current</em> while it is {@code PENDING} or {@code ONLINE}.</li>
 *   <li><b>Cache owner</b> &ndash; the generation whose data is currently in the caches. A new login
 *       becomes owner only when its loaded data is published ({@link #applyLoadedData}); until then
 *       late results of the previous login (e.g. an encounter outcome) still apply to the data
 *       they belong to.</li>
 *   <li><b>Readiness</b> &ndash; {@code LOADING} from pre-login until the post-load checks after
 *       the join, then {@code READY}; {@code FAILED} if those checks failed; {@code UNAVAILABLE}
 *       once offline.</li>
 * </ul>
 *
 * <h2>Typical sequence</h2>
 * <pre>
 * pre-login  beginPendingSession    generation n, PENDING, LOADING, cache owner still n-1
 *            applyLoadedData        caches published, cache owner n
 * join       activate               ONLINE
 *            completePostLoad       unlock checks ran, READY
 * leave      endSessionAndEnqueue   OFFLINE, UNAVAILABLE; save and unload queued
 *            applyIfInactive        caches removed, entry forgotten
 *
 * pre-login denied, timed out or no join follows:
 *            abandon                OFFLINE, UNAVAILABLE; caller queues the unload
 * </pre>
 *
 * <p>All guarded methods check and act inside one per-player map operation, so a concurrent login
 * or leave cannot slip between check and action. Their actions must be short and must not block.
 * Database work belongs in {@link #enqueue}, which runs operations of the same player one after
 * another.</p>
 */
@Component
public class PlayerLoadCoordinator {

    /** Where a login stands between pre-login and logout. */
    public enum Presence {
        /** Data is loading during pre-login; the player has not entered the world yet. */
        PENDING,
        /** The player joined the world. */
        ONLINE,
        /** The player left or the pending login was given up; waiting to be unloaded. */
        OFFLINE
    }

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
     * @param session the login that went offline
     * @param completion completes with the queued operation
     */
    public record EndedSession<T>(Session session, CompletableFuture<T> completion) {
    }

    /** Mutable per-player state; only changed inside a map operation on the player's entry. */
    private static final class SessionState {

        private final long generation;
        private volatile Presence presence;
        /** Generation whose data is currently cached; 0 if no login has published data yet. */
        private volatile long cacheOwner;
        private volatile PlayerDataReadinessState readiness;

        private SessionState(long generation, Presence presence) {
            this.generation = generation;
            this.presence = presence;
            this.readiness = presence == Presence.OFFLINE
                    ? PlayerDataReadinessState.UNAVAILABLE
                    : PlayerDataReadinessState.LOADING;
        }

        private boolean is(Session session) {
            return generation == session.generation();
        }

        /** Pending or online: the login may still load and change its data. */
        private boolean isCurrent(Session session) {
            return is(session) && presence != Presence.OFFLINE;
        }

        private boolean ownsLoadingCache(Session session) {
            return is(session)
                    && presence == Presence.ONLINE
                    && cacheOwner == session.generation()
                    && readiness == PlayerDataReadinessState.LOADING;
        }

        private void goOffline() {
            presence = Presence.OFFLINE;
            readiness = PlayerDataReadinessState.UNAVAILABLE;
        }
    }

    private final Map<UUID, SessionState> sessions = new ConcurrentHashMap<>();
    private final AtomicLong generationCounter = new AtomicLong();
    private final PlayerOperationQueue queue = new PlayerOperationQueue();

    // ------------------------------------------------------------ login lifecycle

    /**
     * Starts a new pending login unless the player is already online.
     *
     * <p>An older pending login of the same player (a second connection, or one that never joined)
     * is superseded: the newest connection wins. Running work of the older login is not cancelled;
     * its generation checks keep it from publishing. The caches keep their previous owner until this
     * login publishes or adopts its data.</p>
     *
     * <p>Shares the lock with {@link #endSessionAndEnqueue}, so a logout either completes before this
     * login starts or this login's load queues behind the logout's save &ndash; never in between.</p>
     *
     * @param player the player who is connecting
     * @return the new login, or empty if the player is still online
     */
    public synchronized Optional<Session> beginPendingSession(UUID player) {
        Objects.requireNonNull(player, "player");
        long generation = generationCounter.incrementAndGet();
        AtomicBoolean started = new AtomicBoolean();
        sessions.compute(player, (ignored, previous) -> {
            if (previous != null && previous.presence == Presence.ONLINE) {
                return previous;
            }
            SessionState next = new SessionState(generation, Presence.PENDING);
            next.cacheOwner = previous == null ? 0 : previous.cacheOwner;
            started.set(true);
            return next;
        });
        return started.get() ? Optional.of(new Session(player, generation)) : Optional.empty();
    }

    /**
     * Moves the player's pending login online after the player entered the world.
     *
     * @param player the player who joined
     * @return the login that went online, or empty if there is no pending login (it was abandoned,
     *         superseded or never started)
     */
    public Optional<Session> activate(UUID player) {
        Objects.requireNonNull(player, "player");
        AtomicReference<Session> activated = new AtomicReference<>();
        runIf(player, state -> state.presence == Presence.PENDING, state -> {
            state.presence = Presence.ONLINE;
            activated.set(new Session(player, state.generation));
        });
        return Optional.ofNullable(activated.get());
    }

    /**
     * Gives up an exact pending login, e.g. because pre-login was denied, timed out or the player
     * never joined. An online, offline or newer login is left untouched.
     *
     * <p>The entry stays (offline) so the caller can queue the unload through
     * {@link #applyIfInactive(Session, BooleanSupplier, Runnable)}.</p>
     *
     * @return whether the login was pending and is now offline
     */
    public boolean abandon(Session session) {
        Objects.requireNonNull(session, "session");
        return runIf(session.player(),
                state -> state.is(session) && state.presence == Presence.PENDING,
                SessionState::goOffline);
    }

    /**
     * Marks the player's current login offline.
     *
     * @param player the player who left
     * @return the login that went offline; used to unload only if no rejoin happened meanwhile
     */
    public Session endCurrentSession(UUID player) {
        SessionState state = sessions.compute(player, (ignored, current) -> {
            if (current == null) {
                return new SessionState(generationCounter.incrementAndGet(), Presence.OFFLINE);
            }
            current.goOffline();
            return current;
        });
        return new Session(player, state.generation);
    }

    /**
     * Ends the current login and queues its follow-up work in one step.
     *
     * <p>Shares the lock with {@link #beginPendingSession}, so a new login either starts before the
     * logout or queues its load behind the logout's work &ndash; never in between.</p>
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

    /** Returns whether the generation is still the player's pending or online login. */
    public boolean isStillCurrent(UUID player, long generation) {
        SessionState state = sessions.get(player);
        return state != null && state.isCurrent(new Session(player, generation));
    }

    /** Returns whether the player is in the world with a login that has not left yet. */
    public boolean isOnline(UUID player) {
        SessionState state = sessions.get(player);
        return state != null && state.presence == Presence.ONLINE;
    }

    /**
     * Captures the online login only after its data has been published.
     *
     * @return the loaded online login, or empty while absent, pending, offline or still loading
     */
    public Optional<Session> currentSession(UUID player) {
        SessionState state = sessions.get(player);
        return state == null || state.presence != Presence.ONLINE || state.cacheOwner != state.generation
                ? Optional.empty() : Optional.of(new Session(player, state.generation));
    }

    // ------------------------------------------------------------ guarded cache access

    /**
     * Runs the action only if the session is still the player's pending or online login.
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
     *         if the player never connected
     */
    public PlayerDataReadiness getReadiness(UUID player) {
        Objects.requireNonNull(player, "player");
        AtomicReference<PlayerDataReadiness> snapshot = new AtomicReference<>();
        sessions.computeIfPresent(player, (ignored, state) -> {
            snapshot.set(new PlayerDataReadiness(state.generation, state.readiness));
            return state;
        });
        PlayerDataReadiness result = snapshot.get();
        return result == null
                ? new PlayerDataReadiness(0, PlayerDataReadinessState.UNAVAILABLE)
                : result;
    }

    /**
     * Marks the exact current login failed while it is still loading. A ready login cannot be
     * downgraded, an offline login stays unloadable, and a stale callback cannot touch a newer
     * login.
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
     * Runs the post-load unlock checks for the online, loading login that owns the caches and marks
     * it {@code READY} on success.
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
        return runAndForgetIf(player,
                state -> state.presence == Presence.OFFLINE && condition.getAsBoolean(),
                cleanup);
    }

    /**
     * Like {@link #applyIfInactive(UUID, BooleanSupplier, Runnable)}, but only for the exact login
     * that ended; a new login in between prevents the cleanup.
     */
    public boolean applyIfInactive(Session session, BooleanSupplier condition, Runnable cleanup) {
        return runAndForgetIf(session.player(),
                state -> state.presence == Presence.OFFLINE && state.is(session)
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
