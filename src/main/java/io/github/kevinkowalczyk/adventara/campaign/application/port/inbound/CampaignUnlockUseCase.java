package io.github.kevinkowalczyk.adventara.campaign.application.port.inbound;

import java.util.UUID;

/** Makes locked campaigns available once their requirements are met. */
public interface CampaignUnlockUseCase {

    /**
     * Evaluates every locked campaign of the player and publishes one availability event per
     * campaign that becomes available. Repeated calls are idempotent.
     */
    void unlockEligibleCampaigns(UUID playerId);
}
