package io.github.kevinkowalczyk.adventara.campaign.application.port.inbound;

import java.util.UUID;

/** Completes campaigns when their configured final quest is completed. */
public interface CampaignCompletionUseCase {

    /**
     * Completes the owning in-progress campaign when the quest is its configured final quest,
     * clears its tracking if it was tracked and then makes dependent campaigns available.
     * Any other quest is ignored.
     */
    void completeCampaignForFinalQuest(UUID playerId, String questKey);
}
