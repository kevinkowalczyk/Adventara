package io.github.kevinkowalczyk.adventara.campaign.application.port.outbound;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Holds the gameplay-time campaign statuses and tracked campaign of loaded players. Calls are
 * synchronous, in-memory and safe from any thread.
 */
public interface CampaignStateStore {

    /** @return the cached status, or empty for unknown campaigns or players that are not loaded */
    Optional<CampaignStatus> get(UUID playerId, CampaignId campaignId);

    /** @return immutable snapshot of all cached statuses of the player, empty if none are cached */
    PlayerCampaignStatuses getAll(UUID playerId);

    /** Stores one changed status and marks the player dirty. */
    void put(UUID playerId, CampaignId campaignId, CampaignStatus status);

    /**
     * Adds statuses that are not cached yet without overwriting existing ones. The player is not
     * marked dirty because the caller has already persisted these statuses.
     */
    void putAll(PlayerCampaignStatuses snapshot);

    /** @return the campaign currently tracked by the player */
    Optional<CampaignId> getTrackedCampaignId(UUID playerId);

    /** Replaces the tracked campaign and marks the player dirty only when it changes. */
    void setTrackedCampaign(UUID playerId, CampaignId campaignId);

    /** Clears the tracked campaign and marks the player dirty when one existed. */
    void clearTrackedCampaign(UUID playerId);
}
