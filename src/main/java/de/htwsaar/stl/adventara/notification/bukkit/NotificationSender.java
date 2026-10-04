package de.htwsaar.stl.adventara.notification.bukkit;

import java.util.UUID;

/** Delivery boundary, called only from the recipient's execution context. */
@FunctionalInterface
public interface NotificationSender {

    /** Returns false when the recipient is no longer available. */
    boolean send(UUID playerId, Notification notification);
}
