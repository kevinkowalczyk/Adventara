package de.htwsaar.stl.adventara.npc.bukkit.menu;

import de.htwsaar.stl.adventara.quest.bukkit.menu.view.QuestView;

/**
 * Combines the visual quest state with the action represented by its menu slot.
 */
public record NpcQuestMenuEntry(
        QuestView view,
        NpcMenuAction action
) {
}
