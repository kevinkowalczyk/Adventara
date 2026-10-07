package de.htwsaar.stl.adventara.encounters.bukkit;

import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStartFeedback;
import de.htwsaar.stl.adventara.encounters.domain.service.EncounterStartResult;
import de.htwsaar.stl.adventara.notification.bukkit.Notification;
import de.htwsaar.stl.adventara.notification.bukkit.NotificationManager;
import de.htwsaar.stl.adventara.notification.bukkit.NotificationPriority;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/** Uses the existing notification queue, which dispatches through the player's scheduler. */
@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class BukkitEncounterStartFeedback implements EncounterStartFeedback {
    private final NotificationManager notifications;

    @Override
    public void send(UUID playerId, EncounterStartResult result) {
        Component message = switch (result) {
            case STARTED -> Component.text(
                    "The attack has begun. Defend the area!", NamedTextColor.GOLD);
            case ALREADY_RUNNING -> Component.text(
                    "Someone is already defending this area. Try again later.",
                    NamedTextColor.YELLOW);
            case UNKNOWN_ENCOUNTER, FAILED -> Component.text(
                    "The attack could not be started. Please try again later.", NamedTextColor.RED);
            case ABORTED -> Component.text("The attack was cancelled.", NamedTextColor.GRAY);
        };
        notifications.enqueue(playerId, new EncounterMessage(message));
    }

    private record EncounterMessage(Component message) implements Notification {
        @Override
        public void send(Player player) {
            player.sendMessage(message);
        }

        @Override
        public Duration displayDuration() {
            return Duration.ZERO;
        }

        @Override
        public NotificationPriority priority() {
            return NotificationPriority.NORMAL;
        }
    }
}
