package io.github.kevinkowalczyk.adventara.notification.application.port.outbound;

import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationDeliveryResult;
import java.util.UUID;

/** Synchronous output handoff performed from the recipient's execution context. */
@FunctionalInterface
public interface NotificationSender {

    /**
     * Attempts the output handoff synchronously without scheduling another callback.
     *
     * @param playerId non-null recipient identifier
     * @param notification non-null immutable notification data
     * @return {@code DELIVERED} when output was handed off, {@code UNAVAILABLE} when the
     *     recipient cannot be resolved, or {@code FAILED} after an output exception
     * @throws NullPointerException if either argument is {@code null}
     */
    NotificationDeliveryResult send(UUID playerId, Notification notification);
}
