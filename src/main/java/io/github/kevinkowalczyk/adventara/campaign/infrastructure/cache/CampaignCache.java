package io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignStateStore;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * In-memory campaign statuses and tracked campaign selections grouped by player, plus the bulk
 * operations used by load, save and unload. Player changes mark the owner dirty; loading persisted
 * data does not.
 */
public interface CampaignCache extends CampaignStateStore {

    /** Removes and returns a player's cached statuses. */
    Map<CampaignId, CampaignStatus> remove(UUID player);

    /** Returns immutable snapshots for every cached player. */
    Map<UUID, Map<CampaignId, CampaignStatus>> getAllCached();

    /** Restores a persisted tracked campaign without marking the player dirty. */
    void loadTrackedCampaign(UUID playerId, Optional<CampaignId> campaignId);

    /** Marks a player dirty without changing a campaign status. */
    void markDirty(UUID player);

}
