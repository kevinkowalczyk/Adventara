package io.github.kevinkowalczyk.adventara.campaign.domain.events;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Published when a locked campaign becomes available to a player. */
@Getter
@RequiredArgsConstructor
public class CampaignAvailableEvent implements PlayerEvent {

    private final UUID player;
    private final CampaignId campaignId;

}
