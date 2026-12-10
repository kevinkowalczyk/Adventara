package io.github.kevinkowalczyk.adventara.campaign.domain.events;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Published after a player successfully starts an available campaign. */
@Getter
@RequiredArgsConstructor
public class CampaignActivatedEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final CampaignId campaignId;

    @Override
    public String debugDescription() {
        return "campaign=%s".formatted(campaignId);
    }

}
