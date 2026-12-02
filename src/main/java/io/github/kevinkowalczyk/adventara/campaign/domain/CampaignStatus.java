package io.github.kevinkowalczyk.adventara.campaign.domain;

/** Describes a player's current state within a campaign. */
public enum CampaignStatus {
    /** Requirements are not fulfilled yet. */
    LOCKED,
    /** The campaign may be started by the player. */
    AVAILABLE,
    /** The campaign is currently playable. */
    IN_PROGRESS,
    /** The campaign's configured final quest was completed. */
    COMPLETED
}
