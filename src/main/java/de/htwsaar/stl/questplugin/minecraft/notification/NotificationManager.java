package de.htwsaar.stl.questplugin.minecraft.notification;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class NotificationManager {

    private static final int MAX_QUEUE_SIZE = 6;

    private final Map<UUID, NotificationQueue> notifications = new HashMap<>();
    private final JavaPlugin plugin;

    public NotificationManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void clearPlayerNotifications(UUID player) {
        notifications.remove(player);
    }

    public void enqueue(UUID player, Notification notification) {
        NotificationQueue queue = notifications.computeIfAbsent(player,
                id -> new NotificationQueue());

        // If there are more than 6 Notifications don't do anything.
        if (queue.size() >= MAX_QUEUE_SIZE) {
            return;
        }

        queue.add(notification);

        if (!queue.isDisplaying()) {
            queue.setDisplaying(true);
            showNext(player);
        }
    }

    private void showNext(UUID player) {
        NotificationQueue queue = notifications.get(player);

        if (queue == null) {
            return;
        }

        Notification notification = queue.poll();

        if (notification == null) {
            queue.setDisplaying(false);
            notifications.remove(player);
            return;
        }

        Player bukkitPlayer = Bukkit.getPlayer(player);

        if (bukkitPlayer != null) {
            notification.send(bukkitPlayer);
        }

        Bukkit.getScheduler().runTaskLater(
                plugin,
                () -> showNext(player),
            notification.displayDuration()
        );
    }
}