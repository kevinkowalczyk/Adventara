package de.htwsaar.stl.adventara.bukkit.gui;

import org.bukkit.entity.Player;

/** Opens one quest's detail view from another menu without exposing the quest menu implementation. */
public interface QuestDetailOpener {

    void openDetail(Player player, String questId, AdventaraMenu parent);
}
