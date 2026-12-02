package io.github.kevinkowalczyk.adventara.notification.application.port.inbound;

import io.github.kevinkowalczyk.adventara.TaskHandle;
import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationSession;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/**
 * Coordinates bounded notification sequences independently of platform scheduling.
 * Lifecycle and queue operations are thread-safe. Only delivery requires the recipient context;
 * the caller establishes that context before invoking {@link #deliverNext}.
 */
public interface NotificationCoordinator {

    /**
     * Adds a notification and returns a session only when its sequence needs its first delivery.
     * This method is safe to call from any thread. Empty means the notification was rejected,
     * appended to an existing sequence, or admission has stopped.
     *
     * @param playerId recipient identifier
     * @param notification immutable notification content
     * @return the new sequence session when the caller should schedule its first player callback
     */
    Optional<NotificationSession> enqueue(UUID playerId, Notification notification);

    /**
     * Delivers the next queued notification in the recipient's execution context. A sender
     * exception is treated as {@code FAILED}; failed delivery keeps the sequence and reserves
     * the notification's display duration plus the gap. {@code UNAVAILABLE} discards the sequence.
     *
     * @param playerId recipient identifier
     * @param session expected current sequence
     * @return delay before the next delivery, or empty when the sequence is stale, unavailable,
     *     or finished
     */
    Optional<Duration> deliverNext(UUID playerId, NotificationSession session);

    /**
     * Checks whether a session still owns the recipient's active sequence.
     *
     * @param playerId recipient identifier
     * @param session expected sequence
     * @return whether the session is current and admission has not stopped
     */
    boolean isCurrent(UUID playerId, NotificationSession session);

    /**
     * Discards a sequence only when the supplied session still owns it; stale callbacks
     * are ignored.
     *
     * @param playerId recipient identifier
     * @param session sequence to discard
     */
    void discard(UUID playerId, NotificationSession session);

    /**
     * Attaches the sequence's sole cancellable continuation. A stale sequence or late duplicate
     * handle is cancelled immediately instead of replacing the pending handle.
     *
     * @param playerId recipient identifier
     * @param session sequence that owns the continuation
     * @param continuation pending elapsed-time task
     */
    void attachContinuation(UUID playerId, NotificationSession session, TaskHandle continuation);

    /**
     * Clears all queued notifications and cancels the recipient's pending continuation.
     *
     * @param playerId recipient identifier
     */
    void clearPlayerNotifications(UUID playerId);

    /** Stops admission, discards active queues, and cancels all pending continuations. */
    void stop();
}
