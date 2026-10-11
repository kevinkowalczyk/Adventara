package de.htwsaar.stl.adventara.dialogue.bukkit.adapter;

import de.htwsaar.stl.adventara.dialogue.application.port.NpcQuestMenuPort;
import de.htwsaar.stl.adventara.quest.bukkit.menu.npc.NpcQuestMenus;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Opens the NPC quest menu of the quest feature from a dialogue choice. */
@Component
@RequiredArgsConstructor
public class NpcQuestMenuAdapter implements NpcQuestMenuPort {
    private final NpcQuestMenus menus;

    @Override
    public void open(UUID player, String npcId, String npcName) {
        menus.open(player, npcId, npcName);
    }
}
