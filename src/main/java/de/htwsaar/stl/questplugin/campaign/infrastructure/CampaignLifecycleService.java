package de.htwsaar.stl.questplugin.campaign.infrastructure;

import java.util.UUID;

/**
 * Applies the allowed state transitions of a player's campaigns and emits
 * the corresponding campaign events.
 */
public interface CampaignLifecycleService {

    /** Selects an in-progress campaign for tracking without changing campaign states. */
    void selectCampaign(UUID playerId, String campaignId);

    /** Starts an available campaign, tracks it and evaluates its quests. */
    void activateCampaign(UUID player, String campaignId);

    /** Completes an in-progress campaign and checks newly eligible campaigns. */
    void completeCampaign(UUID player, String campaignId);

    /** Makes all currently locked campaigns available when their requirements are met. */
    void unlockEligibleCampaigns(UUID player);

}
