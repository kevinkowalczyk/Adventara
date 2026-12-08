package io.github.kevinkowalczyk.adventara.delivery.application.port.inbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.delivery.domain.DeliveryResult;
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
     * @param questId definition ID of the player's quest
     * @param objectiveKey key of the delivery objective within that quest
     * @return successful delivery or the explicit reason why delivery was rejected
     */
    DeliveryResult deliver(UUID playerId, NpcId npcId, QuestId questId, ObjectiveKey objectiveKey);
}
