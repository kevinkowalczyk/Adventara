package de.htwsaar.stl.questplugin.campaign.infrastructure.cache;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * In-memory campaign statuses and tracked campaign selections grouped by player.
 * Player changes mark the owner dirty; loading persisted data does not.
 */
public interface CampaignCache {

    /** Stores one changed status and marks the player dirty. */
    void put(UUID player, String campaignId, CampaignStatus status);

    /** Adds statuses loaded or initialized for a player without overwriting existing ones. */
    void putAll(UUID player, Map<String, CampaignStatus> campaignStatusMap);

    /** Returns the cached status for one campaign. */
    Optional<CampaignStatus> get(UUID player, String campaignId);

    /** Returns an immutable snapshot of a player's statuses. */
    Map<String, CampaignStatus> getAll(UUID player);

    /** Removes and returns a player's cached statuses. */
    Map<String, CampaignStatus> remove(UUID player);

    /** Returns immutable snapshots for every cached player. */
    Map<UUID, Map<String, CampaignStatus>> getAllCached();

    /** Replaces the tracked campaign and marks the player dirty only when it changes. */
    void setTrackedCampaign(UUID playerId, String campaignId);

    /** Restores a persisted tracked campaign without marking the player dirty. */
    void loadTrackedCampaign(UUID playerId, Optional<String> campaignId);

    /** Returns the campaign currently tracked by the player. */
    Optional<String> getTrackedCampaign(UUID playerId);

    /** Clears the tracked campaign and marks the player dirty when one existed. */
    void clearTrackedCampaign(UUID playerId);

    /** Marks a player dirty without changing a campaign status. */
    void markDirty(UUID player);

}
