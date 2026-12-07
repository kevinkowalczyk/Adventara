package io.github.kevinkowalczyk.adventara.campaign.infrastructure.database;

import io.github.kevinkowalczyk.adventara.campaign.application.port.CampaignStatusRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;

import java.util.*;

/** Database access for persisted player-to-campaign status mappings. */
public interface CampaignDao extends CampaignStatusRepository {

    /** Persists all supplied campaign statuses for an existing player. */
    void savePlayer(UUID player, Map<String, CampaignStatus> statuses);

    /** Returns campaign ids that have no database row for the player. */
    Set<String> getMissingCampaignIds(UUID player, Set<String> campaignIds);

    /** Reads one persisted campaign status. */
    Optional<CampaignStatus> getCampaignStatus(UUID player, String campaignId);

    /** Updates one persisted campaign status. */
    void setCampaignStatus(UUID player, String campaignId, CampaignStatus status);

    /** Reads every persisted campaign status for a player. */
    Map<String, CampaignStatus> getCampaignStatuses(UUID player);

    /** Returns campaign ids that have a given persisted status. */
    Set<String> getCampaignIdsWithStatus(UUID player, CampaignStatus status);

    /** Replaces or clears the single persisted tracked campaign of a player. */
    void saveTrackedCampaign(UUID playerId, Optional<String> campaignId);

    /** Returns the player's persisted tracked campaign. */
    Optional<String> getTrackedCampaignId(UUID playerId);

    /** Deletes every persisted campaign status; intended for test cleanup. */
    void clearAllCampaignStatuses();
}
