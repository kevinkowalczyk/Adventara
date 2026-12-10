package io.github.kevinkowalczyk.adventara.campaign.application.port.inbound;

import java.util.Collection;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Reads cached campaign tracking and statuses without changing campaign state.
 *
 * <p>All queries are synchronous cache reads that may run on any thread. While player data is
 * still loading, results may be incomplete; callers that need a complete view check readiness.</p>
 */
public interface PlayerCampaignStateReader {

    /**
     * @param playerId the player whose tracked campaign is read
     * @return the tracked campaign identifier, or empty when no campaign is tracked
     */
    Optional<CampaignId> getTrackedCampaignId(UUID playerId);

    /**
     * @param playerId the player whose campaign status is read
     * @param campaignId the campaign whose status is read
     * @return the current status, or empty when no status is cached
     */
    Optional<CampaignStatus> getCampaignStatus(UUID playerId, CampaignId campaignId);

    /**
     * @param playerId the player whose statuses are read
     * @return immutable snapshot of all cached statuses indexed by campaign identifier
     */
    PlayerCampaignStatuses getCampaignStatuses(UUID playerId);

    /**
     * @param playerId the player whose statuses are read
     * @param status the status to filter for
     * @return immutable identifiers of campaigns currently in the given status
     */
    Collection<CampaignId> getCampaignIdsWithStatus(UUID playerId, CampaignStatus status);
}
