package de.htwsaar.stl.adventara.campaign.application.port;

import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import java.util.Optional;
import java.util.UUID;

/** Reads cached campaign tracking and status without changing campaign state. */
public interface PlayerCampaignStateReader {

    /**
     * Returns the campaign currently tracked by the player.
     *
     * <p>This synchronous cache query may run on any thread and does not mutate campaign state.</p>
     *
     * @param playerId the player whose tracked campaign is read
     * @return the tracked campaign identifier, or empty when no campaign is tracked
     */
    Optional<String> getTrackedCampaign(UUID playerId);

    /**
     * Returns the player's cached status for a campaign.
     *
     * <p>This synchronous cache query may run on any thread and does not mutate campaign state.</p>
     *
     * @param playerId the player whose campaign status is read
     * @param campaignId the campaign whose status is read
     * @return the current status, or empty when no status is cached
     */
    Optional<CampaignStatus> getCampaignStatus(UUID playerId, String campaignId);
}
