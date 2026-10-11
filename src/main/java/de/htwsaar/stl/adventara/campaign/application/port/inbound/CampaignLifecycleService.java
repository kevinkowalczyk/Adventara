package de.htwsaar.stl.adventara.campaign.application.port.inbound;

import java.util.UUID;

/**
 * Applies the allowed state transitions of a player's campaigns and publishes the matching
 * campaign events. Several campaigns may be in progress while exactly one is tracked.
 *
 * <p>Calls run synchronously on the caller's thread. Activating a campaign unlocks its quests,
 * whose subscribers may use player-bound APIs, so callers must own the player's context.</p>
 */
public interface CampaignLifecycleService {

    /**
     * Handles a menu interaction: starts an available campaign or tracks an in-progress one.
     * Other statuses and unknown campaigns are ignored.
     */
    void interact(UUID playerId, String campaignId);

    /** Selects an in-progress campaign for tracking without changing campaign states. */
    void selectCampaign(UUID playerId, String campaignId);

    /**
     * Starts an available campaign and tracks it. {@code CampaignActivatedEvent} is published
     * before the campaign's quests are unlocked.
     */
    void activateCampaign(UUID playerId, String campaignId);

    /**
     * Completes an in-progress campaign, clears its tracking if it was tracked and then makes
     * campaigns whose requirements are now met available.
     */
    void completeCampaign(UUID playerId, String campaignId);

    /**
     * Completes the owning campaign when the given quest is its configured final quest; any other
     * quest is ignored.
     */
    void completeCampaignForFinalQuest(UUID playerId, String questKey);

    /** Makes all currently locked campaigns available when their requirements are met. */
    void unlockEligibleCampaigns(UUID playerId);
}
