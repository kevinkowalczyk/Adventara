package de.htwsaar.stl.adventara.notification.bukkit;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class BukkitNotificationSender implements NotificationSender {

    @Override
    public boolean send(UUID playerId, Notification notification) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null) {
            return false;
        }
        notification.send(player);
        return true;
    }
}
