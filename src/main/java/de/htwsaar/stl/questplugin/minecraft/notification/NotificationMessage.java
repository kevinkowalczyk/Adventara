package de.htwsaar.stl.questplugin.minecraft.notification;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

public record NotificationMessage(String message, String questName, Sound sound) {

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
}