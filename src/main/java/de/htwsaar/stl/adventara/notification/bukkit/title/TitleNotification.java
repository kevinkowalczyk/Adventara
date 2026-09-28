package de.htwsaar.stl.adventara.notification.bukkit.title;

import de.htwsaar.stl.adventara.notification.bukkit.Notification;
import de.htwsaar.stl.adventara.notification.bukkit.NotificationPriority;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

@RequiredArgsConstructor
public class TitleNotification implements Notification {

    private final Component message;
    private final Component subtitle;
    private final Sound sound;
    private final float volume;
    private final float pitch;
    private final NotificationPriority notificationPriority;

    @Override
    public void send(Player player) {
        player.showTitle(
                Title.title(
                        message,
                        subtitle
                )
        );
        if (sound != null) {
            player.playSound(player.getLocation(),
                    sound,
                    volume,
                    pitch
            );
        }
    }

    @Override
    public long displayDuration() {
        return 40L;
    }

    @Override
    public NotificationPriority priority() {
        return notificationPriority;
    }
}