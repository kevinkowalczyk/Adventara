package io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.UUID;

/**
 * Lets other features capture one player state and test whether an NPC would start a dialogue
 * for it, so selection and their own requirement checks agree on the same snapshot.
 */
public interface DialogueSelectionQuery {
    /**
     * @param player player whose quest, skill and encounter state is read once
     * @return immutable snapshot used for dialogue conditions
     */
    ConditionContext snapshot(UUID player);

    /**
     * @param context snapshot captured by {@link #snapshot}
     * @param npcId NPC whose configured dialogues are considered
     * @return whether one of the NPC's dialogues is available for the context
     */
    boolean hasSelectedDialogue(ConditionContext context, NpcId npcId);
}
