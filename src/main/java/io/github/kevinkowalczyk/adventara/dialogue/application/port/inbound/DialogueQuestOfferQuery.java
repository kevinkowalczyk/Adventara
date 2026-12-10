package io.github.kevinkowalczyk.adventara.dialogue.application.port.inbound;

import io.github.kevinkowalczyk.adventara.dialogue.application.model.DialogueQuestOffer;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import java.util.List;
import java.util.UUID;

/** Provides read-only quest-offer guidance from the player's currently eligible NPC dialogue. */
public interface DialogueQuestOfferQuery {

    /**
     * Finds reachable quest-acceptance choices in the conversation currently selected for an NPC.
     *
     * <p>This synchronous query may run on any thread. It reads one snapshot of cached player state
     * and does not require player execution context. The snapshot may be incomplete while player
     * data is loading, so callers that require fully loaded state must check readiness separately.
     * The query does not open a conversation, execute an action, or change player state.</p>
     *
     * @param playerId the player whose cached quest, skill and encounter state is evaluated
     * @param npcId the NPC whose selected conversation is searched
     * @return reachable acceptance offers in dialogue traversal order, deduplicated by NPC and quest
     */
    List<DialogueQuestOffer> findReachableOffers(UUID playerId, NpcId npcId);
}
