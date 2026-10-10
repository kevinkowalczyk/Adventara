package de.htwsaar.stl.adventara.campaign.application.model;

/** An explicit player action represented by one campaign guidance step. */
public enum CampaignGuidanceAction {
    /** Complete a ready quest in the journal and claim its rewards. */
    CLAIM_REWARD,
    /** Continue the objectives of an active quest. */
    TRACK_OBJECTIVES,
    /** Accept an unlocked default quest through the journal. */
    ACCEPT_FROM_JOURNAL,
    /**
     * Interact with the NPC menu once to unlock a default quest; acceptance remains a separate
     * explicit journal action after the unlock.
     */
    UNLOCK_AT_NPC,
    /** Accept an unlocked default quest through an NPC menu. */
    ACCEPT_AT_NPC,
    /** Accept a quest through a currently reachable dialogue choice. */
    ACCEPT_IN_DIALOGUE
}
