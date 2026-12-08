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
 * <p>Every login gets a generation; work started for one login checks it before touching caches.
 * Guarded methods check and act inside one per-player map operation, so they must stay short and
 * must not block. Database work goes through {@link #enqueue}. Concepts and the login sequence are
 * described in {@code docs/architecture/playerdata/lifecycle.md}.</p>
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
     * <p>An older pending login of the same player is superseded. Its running work is not cancelled;
     * its generation checks stop it from publishing.</p>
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
     * Moves the player's pending login online.
     *
     * @return the login that went online, or empty if there was no pending login to activate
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
     * Gives up an exact pending login. The entry stays offline so the caller can queue the unload
     * through {@link #applyIfInactive(Session, BooleanSupplier, Runnable)}.
     *
     * @return whether the login was pending and is now offline
     */
    public boolean abandon(Session session) {
        Objects.requireNonNull(session, "session");
        return runIf(session.player(),
                state -> state.is(session) && state.presence == Presence.PENDING,
                SessionState::goOffline);
    }

    /** Marks the player's current login offline. Only {@link #endSessionAndEnqueue} calls this. */
    private Session endCurrentSession(UUID player) {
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
     * Ends the current login and queues its follow-up work in one step. Shares the lock with
     * {@link #beginPendingSession}, so a rejoin never slips in between.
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

    /** Returns the online login only once its data is published; empty while loading. */
    public Optional<Session> currentSession(UUID player) {
        SessionState state = sessions.get(player);
        return state == null || state.presence != Presence.ONLINE || state.cacheOwner != state.generation
                ? Optional.empty() : Optional.of(new Session(player, state.generation));
    }

    // ------------------------------------------------------------ guarded cache access

    /** Runs the action only if the session is still the player's pending or online login. */
    public boolean applyIfCurrent(Session session, Runnable action) {
        return runIf(session.player(), state -> state.isCurrent(session), state -> action.run());
    }

    /**
     * Publishes or adopts cache data and makes this login the cache owner, after which the previous
     * login's late results can no longer touch the caches.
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
     * Applies a late result to the login whose data is still cached, even if that login is offline.
     *
     * @return whether that login still owned the caches and the action ran
     */
    public boolean applyIfSameSession(Session session, Runnable action) {
        return runIf(session.player(), state -> state.cacheOwner == session.generation(),
                state -> action.run());
    }

    // ------------------------------------------------------------ readiness

    /**
     * Reads readiness of the player's latest login, without touching caches or the database.
     *
     * @return the latest generation and its readiness; generation 0 and {@code UNAVAILABLE} if the
     *         player never connected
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
     * Marks the exact current login failed while it is still loading. A ready or offline login and
     * a newer login are never touched.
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
     * Runs the post-load checks for the online login that owns the caches and marks it {@code READY}
     * on success. Readiness stays {@code LOADING} while the checks run; if they throw, the exception
     * propagates and the caller marks the login failed.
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
     * Runs the cleanup of an offline player if the condition allows it, then forgets the entry. A
     * rejected condition keeps the entry so a later save can retry.
     *
     * @param condition short in-memory check, e.g. "no unsaved changes"
     * @return whether the cleanup ran
     */
    public boolean applyIfInactive(UUID player, BooleanSupplier condition, Runnable cleanup) {
        return applyIfInactive(player, state -> true, condition, cleanup);
    }

    /** Like the UUID variant, but only for the exact login that ended; a rejoin prevents it. */
    public boolean applyIfInactive(Session session, BooleanSupplier condition, Runnable cleanup) {
        return applyIfInactive(session.player(), state -> state.is(session), condition, cleanup);
    }

    private boolean applyIfInactive(
            UUID player,
            Predicate<SessionState> sameLogin,
            BooleanSupplier condition,
            Runnable cleanup
    ) {
        return runAndForgetIf(player,
                state -> state.presence == Presence.OFFLINE && sameLogin.test(state)
                        && condition.getAsBoolean(),
                cleanup);
    }

    // ------------------------------------------------------------ operation queue

    /** Appends work to the player's queue; it starts after the previous operation, whatever its outcome. */
    public <T> CompletableFuture<T> enqueue(UUID player, Supplier<CompletableFuture<T>> operation) {
        return queue.enqueue(player, operation);
    }

    // ------------------------------------------------------------ helpers

    /** Checks and acts atomically on the player's entry and keeps it. */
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
