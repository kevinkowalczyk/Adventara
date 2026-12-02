package io.github.kevinkowalczyk.adventara;

import java.time.Duration;
import java.util.UUID;

/**
 * Dispatches tasks to the execution context that owns their platform state.
 * There need not be one shared main thread. Parameters use only Java types;
 * cancellable background work returns a platform-independent TaskHandle.
 * Adapters resolve identifiers and choose the appropriate scheduler.
 *
 * <p>Tasks may be submitted from any thread. Global, player and position tasks
 * must remain short and must not block on database I/O or other execution
 * contexts. Background tasks must not access state owned by those contexts.</p>
 */
public interface PlatformTaskScheduler {

    /**
     * Schedules work for global state, without access to player or local world state.
     *
     * @param task non-null work to dispatch; return does not acknowledge execution
     */
    void executeGlobal(Runnable task);

    /**
     * Schedules independent background work as soon as possible.
     * Async submissions have no ordering or mutual-exclusion guarantee.
     *
     * @param task non-null background work
     * @return cancellation handle; acceptance does not acknowledge completion
     */
    TaskHandle executeAsync(Runnable task);

    /**
     * Schedules background work after a non-negative elapsed-time delay.
     * A zero delay is equivalent to executeAsync. Delays are independent of ticks.
     * Durations must fit in a signed long number of nanoseconds.
     *
     * @param delay non-null, non-negative elapsed-time delay
     * @param task non-null background work
     * @return cancellation handle; cancellation does not undo completed work
     */
    TaskHandle scheduleAsync(Duration delay, Runnable task);

    /**
     * Schedules background work at a fixed elapsed-time rate. The initial delay
     * must be non-negative and the period strictly positive. Durations must fit
     * in a signed long number of nanoseconds. Cancel the returned handle to stop
     * future runs. Callers needing serialization must provide their own coordination.
     *
     * @param initialDelay non-null, non-negative delay before the first run
     * @param period non-null, strictly positive interval between runs
     * @param task non-null background work
     * @return handle used to cancel future runs
     */
    TaskHandle scheduleAsyncAtFixedRate(Duration initialDelay, Duration period, Runnable task);

    /**
     * Schedules work in the context owning the currently connected player.
     * Execution follows that player when its owning context changes.
     *
     * @param playerId non-null identifier of the connected player
     * @param task non-null work accessing only state owned by that player context
     * @return whether the task was accepted; false if the player is unavailable.
     * An accepted task may still be dropped if the player leaves before execution.
     */
    boolean executeForPlayer(UUID playerId, Runnable task);

    /**
     * Schedules work in the context owning a fixed horizontal world position.
     * Coordinates are integral world coordinates, not region identifiers.
     * This context must not be used for a player that can move elsewhere.
     *
     * @param worldId non-null identifier of the world
     * @param x block X coordinate
     * @param z block Z coordinate
     * @param task non-null work accessing only state owned by this position
     * @return whether the task was accepted; false if the world is unavailable.
     */
    boolean executeAt(UUID worldId, int x, int z, Runnable task);
}
