package io.github.kevinkowalczyk.adventara.npc.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.npc.application.port.outbound.NpcQuestMenuPort;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.bukkit.menu.npc.NpcQuestMenus;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Opens the NPC quest menu of the quest feature, titled "<Name> · Quests". */
@Component
@RequiredArgsConstructor
public class QuestNpcMenuAdapter implements NpcQuestMenuPort {
    private final NpcQuestMenus menus;

    @Override
    public void open(UUID player, NpcId npcId, String displayName) {
        menus.open(player, npcId, displayName);
    }
}
