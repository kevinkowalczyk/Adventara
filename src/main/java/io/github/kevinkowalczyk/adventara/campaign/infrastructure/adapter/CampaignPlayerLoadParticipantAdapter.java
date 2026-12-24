package io.github.kevinkowalczyk.adventara.campaign.infrastructure.adapter;

import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignUnlockUseCase;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.outbound.PlayerLoadParticipant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Campaign statuses and unlocks during a player's login. */
@Component
// Before the quest participant: unlocking campaigns decides which quests are playable.
@Order(100)
@RequiredArgsConstructor
public class CampaignPlayerLoadParticipantAdapter implements PlayerLoadParticipant {

    private final CampaignStatusInitializer statuses;
    private final CampaignUnlockUseCase unlocks;

    @Override
    public void reconcile(UUID player) {
        statuses.initializeMissing(player);
    }

    @Override
    public void unlock(UUID player) {
        unlocks.unlockEligibleCampaigns(player);
    }
}
