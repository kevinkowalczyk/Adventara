package de.htwsaar.stl.adventara.bukkit.gui.style;

import de.htwsaar.stl.adventara.bukkit.gui.lore.LoreRenderer;
import org.bukkit.entity.Player;

/** Short action-bar answers to menu actions, each with a matching sound. */
public final class MenuFeedback {

    public static final String SIDEBAR_FULL = "Sidebar is full – untrack a quest first.";
    public static final String UNAVAILABLE = "That is not possible right now.";

    private MenuFeedback() {
    }

    public static void success(Player player, String message) {
        player.sendActionBar(LoreRenderer.title(message, MenuColor.DONE));
        MenuSounds.success(player);
    }

    public static void info(Player player, String message) {
        player.sendActionBar(LoreRenderer.title(message, MenuColor.TEXT));
        MenuSounds.click(player);
    }

    public static void error(Player player, String message) {
        player.sendActionBar(LoreRenderer.title(message, MenuColor.ERROR));
        MenuSounds.error(player);
    }
}
