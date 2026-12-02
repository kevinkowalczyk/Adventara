package io.github.kevinkowalczyk.adventara.campaign.application.model;

/** An explicit player action represented by one campaign guidance step. */
public enum CampaignGuidanceAction {
    /** Complete a ready quest in the journal and claim its rewards. */
    CLAIM_REWARD,
    /** Continue the objectives of an active quest. */
    TRACK_OBJECTIVES,
    /** Accept an unlocked default quest through the journal. */
    ACCEPT_FROM_JOURNAL,
    /**
     * Accept a locked default quest in the NPC menu; the NPC unlocks and accepts it in one click.
     */
    UNLOCK_AT_NPC,
    /** Accept an unlocked default quest through an NPC menu. */
    ACCEPT_AT_NPC,
    /** Accept a quest through a currently reachable dialogue choice. */
    ACCEPT_IN_DIALOGUE
}
