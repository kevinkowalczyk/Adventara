package io.github.kevinkowalczyk.adventara.campaign.application.port.inbound;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import java.util.UUID;

/**
 * Player interaction with a campaign in the campaign menu. Runs synchronously on the caller's
 * thread; starting a campaign unlocks its quests, whose subscribers may use player-bound APIs, so
 * callers must own the player's context.
 */
public interface CampaignInteractionUseCase {

    /**
     * Starts an available campaign (tracking it and then unlocking its quests) or tracks an
     * in-progress one. Locked and completed campaigns and unknown statuses are ignored.
     */
    void interact(UUID playerId, CampaignId campaignId);
}
