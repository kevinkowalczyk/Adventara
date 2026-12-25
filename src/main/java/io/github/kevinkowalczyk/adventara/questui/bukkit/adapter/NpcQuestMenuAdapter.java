package io.github.kevinkowalczyk.adventara.questui.bukkit.adapter;

import io.github.kevinkowalczyk.adventara.dialogue.application.port.outbound.NpcQuestMenuPort;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.questui.bukkit.menu.npc.NpcQuestMenus;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Opens the NPC quest menu for a dialogue choice or an NPC without a dialogue. */
@Component
@RequiredArgsConstructor
public class NpcQuestMenuAdapter implements NpcQuestMenuPort {
    private final NpcQuestMenus menus;

    @Override
    public void open(UUID player, NpcId npcId, String npcName) {
        menus.open(player, npcId, npcName);
    }
}
