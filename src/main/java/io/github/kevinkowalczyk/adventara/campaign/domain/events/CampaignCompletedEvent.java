package io.github.kevinkowalczyk.adventara.campaign.domain.events;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Published after a player completes an in-progress campaign. */
@Getter
@RequiredArgsConstructor
public class CampaignCompletedEvent implements PlayerEvent {

    private final UUID player;
    private final CampaignId campaignId;

}
