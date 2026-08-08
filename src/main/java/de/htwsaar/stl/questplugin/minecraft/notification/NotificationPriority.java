package de.htwsaar.stl.questplugin.minecraft.notification;

public enum NotificationPriority {
    /**
     * Highest Priority. Displayed before all other Notifications
     */
    HIGH,

    /**
     * Normal gameplay notifications.
     */
    NORMAL,

    /**
     * Lowest priority. Displayed only when no higher priority exists.
     */
    LOW,
}
