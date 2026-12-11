package io.github.kevinkowalczyk.adventara.campaign.infrastructure.database;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignStatusRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;

import java.util.*;

/** Database access for persisted player-to-campaign status mappings. */
public interface CampaignDao extends CampaignStatusRepository {

    /** Persists all supplied campaign statuses of an existing player. */
    void savePlayer(PlayerCampaignStatuses statuses);

    /** Returns campaign ids that have no database row for the player. */
    Collection<CampaignId> getMissingCampaignIds(UUID player, Collection<CampaignId> campaignIds);

    /** Reads one persisted campaign status. */
    Optional<CampaignStatus> getCampaignStatus(UUID player, CampaignId campaignId);

    /** Updates one persisted campaign status. */
    void setCampaignStatus(UUID player, CampaignId campaignId, CampaignStatus status);

    /** Reads every persisted campaign status for a player, empty when none are stored. */
    PlayerCampaignStatuses getCampaignStatuses(UUID player);

    /** Returns campaign ids that have a given persisted status. */
    Collection<CampaignId> getCampaignIdsWithStatus(UUID player, CampaignStatus status);

    /** Replaces or clears the single persisted tracked campaign of a player. */
    void saveTrackedCampaign(UUID playerId, Optional<CampaignId> campaignId);

    /** Returns the player's persisted tracked campaign. */
    Optional<CampaignId> getTrackedCampaignId(UUID playerId);

    /** Deletes every persisted campaign status; intended for test cleanup. */
    void clearAllCampaignStatuses();
}
