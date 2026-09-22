package de.htwsaar.stl.questplugin.npc.bukkit.menu;

import de.htwsaar.stl.questplugin.minecraft.questmenu.view.QuestView;

/**
 * Combines the visual quest state with the action represented by its menu slot.
 */
public record NpcQuestMenuEntry(
        QuestView view,
        NpcMenuAction action
) {
}
