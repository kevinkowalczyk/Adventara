package io.github.kevinkowalczyk.adventara.campaign.domain.log;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import java.util.Objects;
import java.util.Optional;

/**
 * Statuses and tracked campaign of one player taken together, so that a save writes a consistent pair.
 *
 * @param statuses immutable copy of the campaign statuses
 * @param trackedCampaign the tracked campaign, empty when none is tracked
 */
public record CampaignLogSnapshot(PlayerCampaignStatuses statuses, Optional<CampaignId> trackedCampaign) {

    public CampaignLogSnapshot {
        Objects.requireNonNull(statuses, "statuses");
        Objects.requireNonNull(trackedCampaign, "trackedCampaign");
    }
}
