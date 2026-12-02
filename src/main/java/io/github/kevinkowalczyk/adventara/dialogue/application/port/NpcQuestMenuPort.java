package io.github.kevinkowalczyk.adventara.dialogue.application.port;

import java.util.UUID;

/** Opens the quest menu of an NPC for a player. */
public interface NpcQuestMenuPort {
    /**
     * @param player player who receives the menu
     * @param npcId NPC whose quests are listed
     * @param npcName name of the speaking NPC used in the menu title
     */
    void open(UUID player, String npcId, String npcName);
}
