package de.htwsaar.stl.questplugin.campaign.infrastructure.service;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Coordinates access to campaign definitions and a player's cached campaign
 * statuses. It does not itself decide which lifecycle transition is valid.
 */
public interface CampaignService {

    /** Returns configured campaigns that currently have the requested player status. */
    List<Campaign> getCampaignsWithStatus(UUID player, CampaignStatus status);

    /** Returns a player's cached status for a campaign. */
    Optional<CampaignStatus> getCampaignStatus(UUID player, String campaignId);

    /** Updates a campaign status in the cache and marks the player dirty. */
    void updateStatus(UUID player, String campaignId, CampaignStatus campaignStatus);

    /** Returns the campaign currently tracked by the player. */
    Optional<String> getTrackedCampaign(UUID playerId);

    /** Replaces the tracked campaign without changing any campaign status. */
    void trackCampaign(UUID playerId, String campaignId);

    /** Clears the tracked campaign without changing any campaign status. */
    void clearTrackedCampaign(UUID playerId);

    /** Persists and initializes newly introduced campaign definitions as {@code LOCKED}. */
    void addMissingCampaigns(UUID player, Collection<Campaign> campaigns);

    /** Returns configured campaigns for which the player has no cached status yet. */
    Collection<Campaign> findMissingCampaigns(UUID player);

    /**
     * Returns quests that currently belong to the player's playable scope:
     * standalone quests and quests from campaigns that are in progress.
     */
    Set<String> getPlayableQuestNames(UUID player);
}
