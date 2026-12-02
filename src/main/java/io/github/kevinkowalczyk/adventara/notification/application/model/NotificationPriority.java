package io.github.kevinkowalczyk.adventara.notification.application.model;

/** Relative ordering used when selecting a player's next pending notification. */
public enum NotificationPriority {
    /** Selected before normal and low-priority messages. */
    HIGH,
    /** Selected after high-priority and before low-priority messages. */
    NORMAL,
    /** Selected after high- and normal-priority messages. */
    LOW
}
