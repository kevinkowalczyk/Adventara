package de.htwsaar.stl.adventara.notification.bukkit;

import org.bukkit.entity.Player;

public interface Notification {

    void send(Player player);

    long displayDuration();

    NotificationPriority priority();

}
