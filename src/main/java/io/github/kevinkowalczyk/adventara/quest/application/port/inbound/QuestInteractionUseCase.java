package io.github.kevinkowalczyk.adventara.quest.application.port.inbound;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.lifecycle.AcceptanceResult;
import java.util.UUID;

/**
 * Player-driven quest transitions. Calls must be made from the player's execution context:
 * they synchronously publish the resulting events. The rewards of a completed quest are handed out
 * shortly afterwards, once the completion was saved. Unknown quests and statuses without a matching transition are ignored.
 */
public interface QuestInteractionUseCase {

    /**
     * Handles a journal interaction: accepts an unlocked quest or hands in a ready quest that
     * belongs to the player's playable campaign scope.
     */
    void interact(UUID player, QuestId questId);

    /**
     * Handles an interaction with an NPC offering or receiving the quest. Ready quests are handed
     * in, unlocked quests are accepted and locked quests are unlocked and accepted at once if all
     * requirements, including talking to this NPC, are met.
     */
    void interactAtNpc(UUID player, QuestId questId, NpcId npcId);

    /**
     * Starts a quest offered by a dialogue choice. A locked quest is unlocked and accepted at once if its
     * required quests and skills are met. The conversation counts as talking to the NPC of the quest.
     *
     * @return {@link AcceptanceResult#ACCEPTED} when the quest is active afterwards, otherwise why not
     */
    AcceptanceResult acceptFromDialogue(UUID player, QuestId questId);
}
