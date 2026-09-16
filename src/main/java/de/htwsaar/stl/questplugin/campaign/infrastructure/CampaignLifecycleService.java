package de.htwsaar.stl.questplugin.campaign.infrastructure;

import java.util.UUID;

/**
 * Applies the allowed state transitions of a player's campaigns and emits
 * the corresponding campaign events.
 */
public interface CampaignLifecycleService {

    /**
     * Selects an available campaign: starts it when none is active or switches
     * from the player's single in-progress campaign.
     */
    void selectCampaign(UUID playerId, String campaignId);

    /**
     * Replaces the player's single in-progress campaign with an available target campaign.
     * Does nothing unless exactly one campaign is in progress and the target is available.
     */
    void switchCampaign(UUID player, String targetCampaignId);

    /**
     * Starts an available campaign only when the player has no campaign in progress,
     * then evaluates the quests belonging to it.
     */
    void activateCampaign(UUID player, String campaignId);

    /** Completes an in-progress campaign and checks newly eligible campaigns. */
    void completeCampaign(UUID player, String campaignId);

    /** Makes all currently locked campaigns available when their requirements are met. */
    void unlockEligibleCampaigns(UUID player);

}
