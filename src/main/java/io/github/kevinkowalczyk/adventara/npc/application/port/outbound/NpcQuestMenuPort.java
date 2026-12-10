package io.github.kevinkowalczyk.adventara.npc.application.port.outbound;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.UUID;

/** Opens the quest menu of an NPC for a player. */
public interface NpcQuestMenuPort {
    /**
     * @param player player who receives the menu
     * @param npcId NPC whose quests are listed
     * @param displayName name of the NPC used in the menu title
     */
    void open(UUID player, NpcId npcId, String displayName);
}
