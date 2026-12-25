package io.github.kevinkowalczyk.adventara.campaign.application.model;

/** Explicit interaction available for a default quest offer at or through an NPC. */
public enum NpcQuestOfferAction {
    /** Interact with the NPC menu once to unlock and accept the quest. */
    UNLOCK_AT_NPC,

    /** Accept the already unlocked quest through the quest journal. */
    ACCEPT_FROM_JOURNAL,

    /** Accept the already unlocked quest through the NPC menu. */
    ACCEPT_AT_NPC
}
