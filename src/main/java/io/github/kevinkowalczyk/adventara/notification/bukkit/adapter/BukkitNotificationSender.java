package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.notification.application.model.Notification;
import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationDeliveryResult;
import io.github.kevinkowalczyk.adventara.notification.application.port.outbound.NotificationSender;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** Resolves, renders, and sends notifications during the recipient's scheduled callback. */
@Slf4j
@Component
@RequiredArgsConstructor
public class BukkitNotificationSender implements NotificationSender {

    private final NotificationPresenter presenter;

    @Override
    public NotificationDeliveryResult send(UUID playerId, Notification notification) {
        try {
            Player player = Bukkit.getPlayer(playerId);
            if (player == null || !player.isOnline()) {
                return NotificationDeliveryResult.UNAVAILABLE;
            }
            presenter.render(notification).send(player);
            return NotificationDeliveryResult.DELIVERED;
        } catch (RuntimeException exception) {
            log.warn("Could not display notification for {}", playerId, exception);
            return NotificationDeliveryResult.FAILED;
        }
    }
}
