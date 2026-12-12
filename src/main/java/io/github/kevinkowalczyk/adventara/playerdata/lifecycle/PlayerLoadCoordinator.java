package io.github.kevinkowalczyk.adventara.playerdata.lifecycle;

import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadiness;
import io.github.kevinkowalczyk.adventara.playerdata.domain.model.PlayerDataReadinessState;
import io.github.kevinkowalczyk.adventara.shared.application.async.Futures;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;

/**
 * Keeps asynchronous player-data work from leaking into the wrong login.
 *
 * <p>Every login gets a generation; work started for one login checks it before touching caches.
 * One lock guards all state. Guarded callbacks run under that lock, so they must be short and must
 * not block or wait for other threads. Database work goes through {@link #enqueue}. Concepts and the
 * login sequence are described in {@code docs/architecture/playerdata/lifecycle.md}.</p>
 */
@Component
public class PlayerLoadCoordinator {

    /** Where a login stands between pre-login and logout. */
    private enum Presence {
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

    /** Per-player state; only touched while holding the coordinator's lock. */
    private static final class SessionState {

        private final long generation;
        private Presence presence;
        /** Generation whose data is currently cached; 0 if no login has published data yet. */
        private long cacheOwner;
        /** Readiness of the login while it is not offline; see {@link #readiness()}. */
        private PlayerDataReadinessState postLoad = PlayerDataReadinessState.LOADING;
        /** Set from going offline until the logout operation of this login has finished, successfully or not. */
        private boolean logoutPending;

        private SessionState(long generation, Presence presence) {
            this.generation = generation;
            this.presence = presence;
        }

        /** Pending or online: the login may still load and change its data. */
        private boolean isCurrent() {
            return presence != Presence.OFFLINE;
        }

        private boolean ownsLoadingCache() {
            return presence == Presence.ONLINE
                    && cacheOwner == generation
                    && postLoad == PlayerDataReadinessState.LOADING;
        }

        /** Offline logins are unavailable whatever their last post-load result was. */
        private PlayerDataReadinessState readiness() {
            return presence == Presence.OFFLINE ? PlayerDataReadinessState.UNAVAILABLE : postLoad;
        }

        private void goOffline() {
            presence = Presence.OFFLINE;
        }
    }

    private final Map<UUID, SessionState> sessions = new HashMap<>();
    private long lastGeneration;
    private final PlayerOperationQueue queue = new PlayerOperationQueue();

    // ------------------------------------------------------------ login lifecycle

    /**
     * Starts a new pending login unless the player is already online.
     *
     * <p>An older pending login of the same player is superseded. Its running work is not cancelled;
     * its generation checks stop it from publishing.</p>
     *
     * @param player the player who is connecting
     * @return the new login, or empty if the player is still online
     */
    public synchronized Optional<Session> beginPendingSession(UUID player) {
        Objects.requireNonNull(player, "player");
        long generation = ++lastGeneration;
        SessionState previous = sessions.get(player);
        if (previous != null && previous.presence == Presence.ONLINE) {
            return Optional.empty();
        }
        SessionState next = new SessionState(generation, Presence.PENDING);
        next.cacheOwner = previous == null ? 0 : previous.cacheOwner;
        sessions.put(player, next);
        return Optional.of(new Session(player, generation));
    }

    /**
     * Moves the player's pending login online.
     *
     * @return the login that went online, or empty if there was no pending login to activate
     */
    public synchronized Optional<Session> activate(UUID player) {
        Objects.requireNonNull(player, "player");
        SessionState state = sessions.get(player);
        if (state == null || state.presence != Presence.PENDING) {
            return Optional.empty();
        }
        state.presence = Presence.ONLINE;
        return Optional.of(new Session(player, state.generation));
    }

    /**
     * Gives up an exact pending login. The entry stays offline so the caller can queue the unload
     * through {@link #applyIfInactive(Session, BooleanSupplier, Runnable)}.
     *
     * @return whether the login was pending and is now offline
     */
    public synchronized boolean abandon(Session session) {
        Objects.requireNonNull(session, "session");
        SessionState state = stateOf(session);
        if (state == null || state.presence != Presence.PENDING) {
            return false;
        }
        state.goOffline();
        return true;
    }

    /** Marks the current login offline with its logout pending. Only {@link #endSessionAndEnqueue} calls this. */
    private Session endCurrentSession(UUID player) {
        SessionState state = sessions.get(player);
        if (state == null) {
            state = new SessionState(++lastGeneration, Presence.OFFLINE);
            sessions.put(player, state);
        } else {
            state.goOffline();
        }
        state.logoutPending = true;
        return new Session(player, state.generation);
    }

    /**
     * Ends the current login and queues its follow-up work in one step. The lock is held across
     * both, so a rejoin never slips in between.
     *
     * <p>The login's logout stays pending until the operation has completed, whatever its outcome.
     * Until then, {@link #applyIfInactive(UUID, BooleanSupplier, Runnable)} refuses to unload it.</p>
     *
     * @param player the player who left
     * @param operation the follow-up work, e.g. saving and unloading the ended login
     * @return the ended login and the queued work's completion
     */
    public synchronized <T> EndedSession<T> endSessionAndEnqueue(
            UUID player,
            Function<Session, CompletableFuture<T>> operation
    ) {
        Session session = endCurrentSession(player);
        // whenComplete runs before the queue sees the result, so the next queued operation sees the cleared flag.
        return new EndedSession<>(session, queue.enqueue(player, () -> Futures.call(() -> operation.apply(session))
                .whenComplete((ignored, failure) -> finishLogout(session))));
    }

    /** Clears the pending logout of the exact login, so a failed logout can be retried by a save. */
    private synchronized void finishLogout(Session session) {
        SessionState state = stateOf(session);
        if (state != null) {
            state.logoutPending = false;
        }
    }

    /** Returns whether the generation is still the player's pending or online login. */
    public synchronized boolean isStillCurrent(UUID player, long generation) {
        SessionState state = sessions.get(player);
        return state != null && state.generation == generation && state.isCurrent();
    }

    /** Returns the online login only once its data is published; empty while loading. */
    public synchronized Optional<Session> currentSession(UUID player) {
        SessionState state = sessions.get(player);
        return state != null && state.presence == Presence.ONLINE && state.cacheOwner == state.generation
                ? Optional.of(new Session(player, state.generation))
                : Optional.empty();
    }

    // ------------------------------------------------------------ guarded cache access

    /** Runs the action only if the session is still the player's pending or online login. */
    public synchronized boolean applyIfCurrent(Session session, Runnable action) {
        SessionState state = stateOf(session);
        if (state == null || !state.isCurrent()) {
            return false;
        }
        action.run();
        return true;
    }

    /**
     * Publishes or adopts cache data and makes this login the cache owner, after which the previous
     * login's late results can no longer touch the caches.
     *
     * @return whether the data was published for the still current login
     */
    public synchronized boolean applyLoadedData(Session session, Runnable publish) {
        SessionState state = stateOf(session);
        if (state == null || !state.isCurrent()) {
            return false;
        }
        publish.run();
        state.cacheOwner = session.generation();
        return true;
    }

    /**
     * Applies a late result to the login whose data is still cached, even if that login is offline.
     *
     * @return whether that login still owned the caches and the action ran
     */
    public synchronized boolean applyIfSameSession(Session session, Runnable action) {
        SessionState state = sessions.get(session.player());
        if (state == null || state.cacheOwner != session.generation()) {
            return false;
        }
        action.run();
        return true;
    }

    // ------------------------------------------------------------ readiness

    /**
     * Reads readiness of the player's latest login, without touching caches or the database.
     *
     * @return the latest generation and its readiness; generation 0 and {@code UNAVAILABLE} if the
     *         player never connected
     */
    public synchronized PlayerDataReadiness getReadiness(UUID player) {
        Objects.requireNonNull(player, "player");
        SessionState state = sessions.get(player);
        return state == null
                ? new PlayerDataReadiness(0, PlayerDataReadinessState.UNAVAILABLE)
                : new PlayerDataReadiness(state.generation, state.readiness());
    }

    /**
     * Marks the exact current login failed while it is still loading. A ready or offline login and
     * a newer login are never touched.
     *
     * @return whether readiness changed from {@code LOADING} to {@code FAILED}
     */
    public synchronized boolean markFailed(Session session) {
        Objects.requireNonNull(session, "session");
        SessionState state = stateOf(session);
        if (state == null || !state.isCurrent() || state.postLoad != PlayerDataReadinessState.LOADING) {
            return false;
        }
        state.postLoad = PlayerDataReadinessState.FAILED;
        return true;
    }

    /**
     * Runs the post-load checks for the online login that owns the caches and marks it {@code READY}
     * on success. Readiness stays {@code LOADING} while the checks run; if they throw, the exception
     * propagates and the caller marks the login failed.
     *
     * @return whether the checks ran and the login became {@code READY}
     */
    public synchronized boolean completePostLoad(Session session, Runnable checks) {
        Objects.requireNonNull(session, "session");
        Objects.requireNonNull(checks, "checks");
        SessionState state = stateOf(session);
        if (state == null || !state.ownsLoadingCache()) {
            return false;
        }
        checks.run();
        // The checks may have re-entered and changed the login; finish only if it still owns the caches.
        if (sessions.get(session.player()) != state || !state.ownsLoadingCache()) {
            return false;
        }
        state.postLoad = PlayerDataReadinessState.READY;
        return true;
    }

    // ------------------------------------------------------------ unloading offline players

    /**
     * Runs the cleanup of an offline player's latest login if the condition allows it, then forgets the
     * entry. Used by save retries: it refuses while that login's logout is still pending, because the
     * logout itself unloads after its encounter outcomes. A rejected condition keeps the entry so a
     * later save can retry.
     *
     * @param condition short in-memory check, e.g. "no unsaved changes"
     * @return whether the cleanup ran
     */
    public synchronized boolean applyIfInactive(UUID player, BooleanSupplier condition, Runnable cleanup) {
        SessionState state = sessions.get(player);
        return state != null && !state.logoutPending && cleanupIfInactive(player, state, condition, cleanup);
    }

    /** Like the UUID variant, but only for the exact login that ended; a rejoin prevents it. */
    public synchronized boolean applyIfInactive(Session session, BooleanSupplier condition, Runnable cleanup) {
        SessionState state = stateOf(session);
        return state != null && cleanupIfInactive(session.player(), state, condition, cleanup);
    }

    private boolean cleanupIfInactive(
            UUID player,
            SessionState state,
            BooleanSupplier condition,
            Runnable cleanup
    ) {
        if (state.isCurrent() || !condition.getAsBoolean()) {
            return false;
        }
        cleanup.run();
        // A callback may have started a new login for the player; remove only the entry checked here.
        sessions.remove(player, state);
        return true;
    }

    // ------------------------------------------------------------ operation queue

    /** Appends work to the player's queue; it starts after the previous operation, whatever its outcome. */
    public <T> CompletableFuture<T> enqueue(UUID player, Supplier<CompletableFuture<T>> operation) {
        return queue.enqueue(player, operation);
    }

    // ------------------------------------------------------------ helpers

    /** The player's entry if it still belongs to this login, otherwise {@code null}. */
    private SessionState stateOf(Session session) {
        SessionState state = sessions.get(session.player());
        return state != null && state.generation == session.generation() ? state : null;
    }
}
