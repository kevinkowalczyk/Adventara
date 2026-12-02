package io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.chat;

import io.github.kevinkowalczyk.adventara.notification.application.model.NotificationPriority;
import io.github.kevinkowalczyk.adventara.notification.bukkit.adapter.RenderedNotification;
import java.time.Duration;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/** Renders a welcome summary in the connected recipient's owning context. */
public record ReadyQuestsWelcomeNotification(int count) implements RenderedNotification {

    @Override
    public void send(Player player) {
        player.sendMessage(message(player.getName()));
    }

    /**
     * Builds a compact welcome message with a clickable journal action.
     *
     * @param playerName literal recipient name, resolved only in the player context
     * @return welcome summary containing the ready count and journal link
     */
    public Component message(String playerName) {
        String summary = count == 1 ? "1 quest ready to complete!" : count + " quests ready to complete!";
        return Component.text("Welcome back, " + playerName + "! ", NamedTextColor.GOLD)
                .append(Component.text("You have " + summary + " ", NamedTextColor.GREEN))
                .append(Component.text("Open your Quest Journal to claim your rewards.",
                        NamedTextColor.AQUA).clickEvent(ClickEvent.runCommand("/quests")));
    }

    @Override
    public Duration displayDuration() {
        return Duration.ofMillis(350);
    }

    @Override
    public NotificationPriority priority() {
        return NotificationPriority.NORMAL;
    }
}
