package de.htwsaar.stl.adventara.bukkit.gui.guidance;

import java.util.Set;
import org.bukkit.entity.Player;

/** Quest actions needed by story guidance cards. */
public interface QuestGuidanceActions {

    void interact(Player player, String questId, Runnable afterAction);

    void toggleTracking(Player player, String questId, Runnable afterAction);

    Set<String> trackedQuests(Player player);
}
