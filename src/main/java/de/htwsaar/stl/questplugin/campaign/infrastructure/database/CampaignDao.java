package de.htwsaar.stl.questplugin.campaign.infrastructure.database;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Database access for persisted player-to-campaign status mappings. */
public interface CampaignDao {

    /** Persists all supplied campaign statuses for an existing player. */
    void savePlayer(UUID player, Map<String, CampaignStatus> statuses);

    /** Returns campaign ids that have no database row for the player. */
    Set<String> getMissingCampaignIds(UUID player, Set<String> campaignIds);

    /** Creates missing rows with the defined initial {@code LOCKED} status. */
    void insertCampaignStatuses(UUID player, Collection<String> campaignIds);

    /** Reads one persisted campaign status. */
    Optional<CampaignStatus> getCampaignStatus(UUID player, String campaignId);

    /** Updates one persisted campaign status. */
    void setCampaignStatus(UUID player, String campaignId, CampaignStatus status);

    /** Reads every persisted campaign status for a player. */
    Map<String, CampaignStatus> getCampaignStatuses(UUID player);

    /** Returns campaign ids that have a given persisted status. */
    Set<String> getCampaignsWithStatus(UUID player, CampaignStatus status);

    /** Replaces or clears the single persisted tracked campaign of a player. */
    void saveTrackedCampaign(UUID playerId, Optional<String> campaignId);

    /** Returns the player's persisted tracked campaign. */
    Optional<String> getTrackedCampaign(UUID playerId);

    /** Deletes every persisted campaign status; intended for test cleanup. */
    void clearAllCampaignStatuses();
}
