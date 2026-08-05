package de.htwsaar.stl.questplugin.minecraft.notification.title;

import de.htwsaar.stl.questplugin.minecraft.notification.Notification;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

@RequiredArgsConstructor
public class TitleNotification implements Notification {

    private final String message;
    private final String questName;
    private final Sound sound;

    @Override
    public void send(Player player) {
        player.showTitle(
                Title.title(
                        Component.text(message),
                        Component.text(questName)
                )
        );
        if (sound != null) {
            player.playSound(player.getLocation(),
                    sound,
                    0.3f,
                    1.0f
            );
        }
    }

    @Override
    public long displayDuration() {
        return 40L;
    }
}