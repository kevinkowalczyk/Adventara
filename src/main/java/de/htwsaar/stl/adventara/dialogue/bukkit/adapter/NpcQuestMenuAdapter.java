package de.htwsaar.stl.adventara.dialogue.bukkit.adapter;

import de.htwsaar.stl.adventara.quest.bukkit.menu.npc.NpcQuestGuiController;
import de.htwsaar.stl.adventara.dialogue.application.port.NpcQuestMenuPort;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Opens the NPC quest menu through the npc feature's menu controller. */
@org.springframework.stereotype.Component
@RequiredArgsConstructor
public class NpcQuestMenuAdapter implements NpcQuestMenuPort {
    private final NpcQuestGuiController menus;

    @Override
    public void open(UUID player, String npcId, String title) {
        menus.openMenu(player, npcId, net.kyori.adventure.text.Component.text(title));
    }
}
