package io.github.kevinkowalczyk.adventara.bukkit.gui.guidance;

import org.bukkit.entity.Player;

/** Quest actions needed by story guidance cards. */
public interface QuestGuidanceActions {

    void interact(Player player, String questId, Runnable afterAction);

    void toggleTracking(Player player, String questId, Runnable afterAction);

    /** Must be called in the player's context. */
    SidebarPresence sidebarPresence(Player player, String questId);
}
