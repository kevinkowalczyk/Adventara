package io.github.kevinkowalczyk.adventara.campaign.application.port.inbound;

import java.util.UUID;

/** Clears the player's tracked campaign when it matches the given campaign. */
public interface CampaignUntrackingUseCase {

    void untrack(UUID playerId, String campaignId);
}
