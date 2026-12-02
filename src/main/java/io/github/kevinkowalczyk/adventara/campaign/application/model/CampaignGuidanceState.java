package io.github.kevinkowalczyk.adventara.campaign.application.model;

/** Describes whether campaign guidance can be calculated for the current player-data session. */
public enum CampaignGuidanceState {
    /** Player data or required post-load checks are still running. */
    LOADING,
    /** Loading or a required post-load operation failed. */
    FAILED,
    /** No player-data login generation is active. */
    UNAVAILABLE,
    /** Player data is ready, but the player has no tracked campaign. */
    NO_TRACKED_CAMPAIGN,
    /** The tracked campaign has one or more concrete next-step actions. */
    AVAILABLE,
    /** A campaign is tracked, but no meaningful next step can currently be derived. */
    NO_STEPS
}
