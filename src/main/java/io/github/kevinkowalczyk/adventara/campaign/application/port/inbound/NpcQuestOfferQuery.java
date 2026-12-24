package io.github.kevinkowalczyk.adventara.campaign.application.port.inbound;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.campaign.application.model.NpcQuestOffer;
import java.util.List;
import java.util.UUID;

/** Provides read-only guidance about visible default quest offers for an NPC. */
public interface NpcQuestOfferQuery {

    /**
     * Finds currently actionable default quest offers associated with an NPC.
     *
     * <p>This synchronous query may run on any thread. It reads cached player state and campaign
     * scope without establishing player execution context or changing quest state. Cached data may
     * be incomplete while player data is loading; callers requiring a complete view must check
     * readiness separately.</p>
     *
     * @param playerId the player whose quest state and visible scope are evaluated
     * @param npcId the NPC whose normal quest-menu offers are evaluated
     * @return actionable offers in the NPC index's stable order, or an empty list when none qualify
     * @throws NullPointerException if the player or NPC identifier is {@code null}
     */
    List<NpcQuestOffer> findOffers(UUID playerId, NpcId npcId);
}
