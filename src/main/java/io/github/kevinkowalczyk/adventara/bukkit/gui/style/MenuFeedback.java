package io.github.kevinkowalczyk.adventara.bukkit.gui.style;

import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarArbiter;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarPriority;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreRenderer;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Short action-bar answers to menu actions, each with a matching sound. Answers claim the action
 * bar with {@link ActionbarPriority#FEEDBACK}, so the wayfinder and ability timers do not
 * overwrite them while they are being read. Call in the player's context.
 */
@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class MenuFeedback {

    public static final String SIDEBAR_FULL = "Sidebar is full – untrack a quest first.";
    public static final String UNAVAILABLE = "That is not possible right now.";

    private final ActionbarArbiter actionbarArbiter;

    public void success(Player player, String message) {
        show(player, LoreRenderer.title(message, MenuColor.DONE));
        MenuSounds.success(player);
    }

    public void info(Player player, String message) {
        show(player, LoreRenderer.title(message, MenuColor.TEXT));
        MenuSounds.click(player);
    }

    public void error(Player player, String message) {
        show(player, LoreRenderer.title(message, MenuColor.ERROR));
        MenuSounds.error(player);
    }

    private void show(Player player, Component message) {
        if (actionbarArbiter.tryDisplay(player.getUniqueId(), ActionbarPriority.FEEDBACK)) {
            player.sendActionBar(message);
        }
    }
}
