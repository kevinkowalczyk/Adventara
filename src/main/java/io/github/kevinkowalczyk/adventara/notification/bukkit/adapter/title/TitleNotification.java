package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.title;

import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.RenderedNotification;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

@RequiredArgsConstructor
public class TitleNotification implements RenderedNotification {

    private static final Duration FADE_IN = Duration.ofMillis(200);
    private static final Duration STAY = Duration.ofMillis(1800);
    private static final Duration FADE_OUT = Duration.ofMillis(400);

    private final Component message;
    private final Component subtitle;
    private final Sound sound;
    private final float volume;
    private final float pitch;
    private final NotificationPriority notificationPriority;

    @Override
    public void send(Player player) {
        player.showTitle(title());
        if (sound != null) {
            player.playSound(player.getLocation(),
                    sound,
                    volume,
                    pitch
            );
        }
    }

    public Title title() {
        return Title.title(message, subtitle, Title.Times.times(FADE_IN, STAY, FADE_OUT));
    }

    @Override
    public Duration displayDuration() {
        return FADE_IN.plus(STAY).plus(FADE_OUT);
    }

    @Override
    public NotificationPriority priority() {
        return notificationPriority;
    }
}
