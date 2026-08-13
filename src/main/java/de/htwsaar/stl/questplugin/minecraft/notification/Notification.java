package de.htwsaar.stl.questplugin.minecraft.notification;

import org.bukkit.entity.Player;

public interface Notification {

    void send(Player player);

    long displayDuration();

    NotificationPriority priority();

}
