package de.htwsaar.stl.adventara.npc.bukkit.adapter;

import de.htwsaar.stl.adventara.npc.application.port.NpcQuestMenuPort;
import de.htwsaar.stl.adventara.quest.bukkit.menu.npc.NpcQuestGuiController;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import net.kyori.adventure.text.Component;

/** Opens the NPC quest menu of the quest feature with the conventional "<Name> Menu" title. */
@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class QuestNpcMenuAdapter implements NpcQuestMenuPort {
    private final NpcQuestGuiController menus;

    @Override
    public void open(UUID player, String npcId, String displayName) {
        menus.openMenu(player, npcId, Component.text(displayName + " Menu"));
    }
}
