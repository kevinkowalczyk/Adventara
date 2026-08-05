package de.htwsaar.stl.questplugin.minecraft.notification;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class NotificationManager {

    private static final long DELAY = 40L;
    private static final int MAX_QUEUE_SIZE = 6;

    private final Map<UUID, NotificationQueue> notifications = new ConcurrentHashMap<>();
    private final JavaPlugin plugin;

    public NotificationManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void clearPlayerNotifications(UUID player) {
        notifications.remove(player);
    }

    public void enqueue(UUID player, NotificationMessage notificationMessage) {
        NotificationQueue queue = notifications.computeIfAbsent(player,
                id -> new NotificationQueue());

        // If there are more than 6 Notifications don't do anything.
        if (queue.size() >= MAX_QUEUE_SIZE) {
            return;
        }

        queue.add(notificationMessage);

        if (!queue.isProcessing()) {
            queue.setProcessing(true);
            showNext(player);
        }
    }

    private void showNext(UUID player) {
        NotificationQueue queue = notifications.get(player);

        if (queue == null) {
            return;
        }

        NotificationMessage notificationMessage = queue.poll();

        if (notificationMessage == null) {
            queue.setProcessing(false);
            notifications.remove(player);
            return;
        }

        Player bukkitPlayer = Bukkit.getPlayer(player);

        if (bukkitPlayer != null) {
            notificationMessage.send(bukkitPlayer);
        }

        Bukkit.getScheduler().runTaskLater(
                plugin,
                () -> showNext(player),
            DELAY
        );
    }
}