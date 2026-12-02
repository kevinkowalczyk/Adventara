package io.github.kevinkowalczyk.adventara.bukkit.gui.navigation;

import io.github.kevinkowalczyk.adventara.bukkit.gui.AdventaraMenu;
import org.bukkit.entity.Player;

/** Navigation to story details without a dependency on the campaign feature. */
public interface StoryMenuOpener {

    /** Opens the tracked story, or a state card when none is tracked, in the player's context. */
    void openTracked(Player player, AdventaraMenu parent);

    /** Opens a specific story in the player's context; back returns to the supplied menu. */
    void openStory(Player player, String campaignId, AdventaraMenu parent);
}
