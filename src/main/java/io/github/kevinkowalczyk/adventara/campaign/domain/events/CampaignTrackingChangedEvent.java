package io.github.kevinkowalczyk.adventara.campaign.domain.events;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import java.util.Optional;
import java.util.UUID;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Published after a deliberate campaign selection changes the tracked campaign. */
@Getter
@RequiredArgsConstructor
public class CampaignTrackingChangedEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final Optional<CampaignId> previousCampaignId;
    private final CampaignId campaignId;

    @Override
    public String debugDescription() {
        return "campaign=%s".formatted(campaignId);
    }
}
