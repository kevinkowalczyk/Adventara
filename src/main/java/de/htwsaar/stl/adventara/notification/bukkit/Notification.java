package de.htwsaar.stl.adventara.notification.bukkit;

import org.bukkit.entity.Player;

import java.time.Duration;

public interface Notification {

    void send(Player player);

    /** Time during which this notification occupies the delivery sequence. */
    Duration displayDuration();

    NotificationPriority priority();

}
