package io.github.kevinkowalczyk.adventara.notification.application.port.outbound;

import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import java.util.UUID;

/** Queues prepared notification data for a recipient through the existing notification system. */
public interface GuidanceNotificationOutput {

    /**
     * Adds the notification to the recipient's existing notification queue.
     * Implementations own recipient scheduling and offline/session handling; callers may
     * submit from any context without accessing platform state. Return indicates queue
     * submission, not completed delivery. A rejected submission may throw a runtime exception;
     * callers must not automatically retry potentially partially accepted work.
     *
     * @param playerId recipient whose normal notification queue receives the item
     * @param notification prepared immutable notification data
     */
    void enqueue(UUID playerId, Notification notification);
}
