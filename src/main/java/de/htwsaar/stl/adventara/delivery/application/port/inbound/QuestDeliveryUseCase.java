package de.htwsaar.stl.adventara.delivery.application.port.inbound;

import de.htwsaar.stl.adventara.delivery.domain.DeliveryResult;
import java.util.UUID;

/** Coordinates item removal and progress for an active NPC delivery objective. */
public interface QuestDeliveryUseCase {

    /**
     * Validates the active objective, removes available items and applies the accepted quantity.
     * The caller must be in the player's owning context; the item gateway owns live inventory
     * access. Partial deliveries are accepted, and no failed operation is automatically retried.
     *
     * @param playerId player delivering the items
     * @param npcId identity of the NPC receiving the delivery
     * @param questKey definition ID of the player's quest
     * @param objectiveKey key of the delivery objective within that quest
     * @return successful delivery or the explicit reason why delivery was rejected
     */
    DeliveryResult deliver(UUID playerId, String npcId, String questKey, String objectiveKey);
}
