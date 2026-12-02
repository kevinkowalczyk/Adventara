package io.github.kevinkowalczyk.adventara.bukkit.gui.guidance;

import org.bukkit.entity.Player;

/** Controls whether campaign guidance and automatic quest tracking appear in a player's sidebar. */
public interface GuidanceSidebarControl {

    /** @return whether guidance and automatic campaign tracking are enabled for the player */
    boolean enabled(Player player);

    /** Sets whether guidance and automatic campaign tracking are enabled for the player. */
    void setEnabled(Player player, boolean enabled);

    /** Toggles the preference and returns its new value. */
    default boolean toggle(Player player) {
        boolean enabled = !enabled(player);
        setEnabled(player, enabled);
        return enabled;
    }
}
