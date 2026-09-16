package de.htwsaar.stl.questplugin.campaign.infrastructure;

import java.util.UUID;

/**
 * Applies the allowed state transitions of a player's campaigns and emits
 * the corresponding campaign events.
 */
public interface CampaignLifecycleService {

    /** Starts an available campaign and evaluates the quests belonging to it. */
    void activateCampaign(UUID player, String campaignId);

    /** Completes an in-progress campaign and checks newly eligible campaigns. */
    void completeCampaign(UUID player, String campaignId);

    /** Makes all currently locked campaigns available when their requirements are met. */
    void unlockEligibleCampaigns(UUID player);

}
