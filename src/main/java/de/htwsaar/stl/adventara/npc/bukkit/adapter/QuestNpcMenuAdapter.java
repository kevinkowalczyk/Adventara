package de.htwsaar.stl.adventara.npc.bukkit.adapter;

import de.htwsaar.stl.adventara.npc.application.port.NpcQuestMenuPort;
import de.htwsaar.stl.adventara.quest.bukkit.menu.npc.NpcQuestMenus;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Opens the NPC quest menu of the quest feature, titled "<Name> · Quests". */
@Component
@RequiredArgsConstructor
public class QuestNpcMenuAdapter implements NpcQuestMenuPort {
    private final NpcQuestMenus menus;

    @Override
    public void open(UUID player, String npcId, String displayName) {
        menus.open(player, npcId, displayName);
    }
}
