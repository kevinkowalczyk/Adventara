package io.github.kevinkowalczyk.adventara.quest.application.model;

import java.util.Objects;

/**
 * Describes one actionable default quest offer associated with an NPC.
 *
 * @param npcId the stable identifier of the NPC associated with the offer
 * @param questId the stable identifier of the quest
 * @param action the explicit interaction currently available to the player
 */
public record NpcQuestOffer(String npcId, String questId, NpcQuestOfferAction action) {

    public NpcQuestOffer {
        Objects.requireNonNull(npcId, "npcId");
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(action, "action");
    }
}
