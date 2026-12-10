package io.github.kevinkowalczyk.adventara.quest.application.port.inbound;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import java.util.List;

/**
 * Looks up playable quests by the NPCs referenced in their definitions. The index is built once
 * from the startup catalogue; lookups are safe from any thread and never change player state.
 */
public interface NpcQuestDirectory {

    /**
     * @param npcId NPC identity; {@code null} yields no quests
     * @return immutable quests that require talking to the NPC, in catalogue order
     */
    List<Quest> offersFor(NpcId npcId);

    /**
     * @param npcId NPC identity; {@code null} yields no quests
     * @return immutable quests with a delivery objective handed in at the NPC, in catalogue order
     */
    List<Quest> deliveriesFor(NpcId npcId);
}
