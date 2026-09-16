package de.htwsaar.stl.questplugin.campaign.infrastructure.cache;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * In-memory campaign statuses grouped by player. Normal status changes mark
 * the owning player dirty; loading a batch of statuses does not.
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

    /** Marks a player dirty without changing a campaign status. */
    void markDirty(UUID player);

}
