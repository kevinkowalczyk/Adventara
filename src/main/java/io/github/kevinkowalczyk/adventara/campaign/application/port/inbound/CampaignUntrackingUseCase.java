package io.github.kevinkowalczyk.adventara.campaign.application.port.inbound;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import java.util.UUID;

/** Clears the player's tracked campaign when it matches the given campaign. */
public interface CampaignUntrackingUseCase {

    void untrack(UUID playerId, CampaignId campaignId);
}
