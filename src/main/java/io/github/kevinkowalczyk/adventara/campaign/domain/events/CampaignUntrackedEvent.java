package io.github.kevinkowalczyk.adventara.campaign.domain.events;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.debug.DebuggableEvent;
import io.github.kevinkowalczyk.adventara.playerdata.domain.events.PlayerEvent;
import java.util.Objects;
import java.util.UUID;

/** Published after the player's tracked campaign is cleared. */
public record CampaignUntrackedEvent(UUID player, CampaignId campaignId)
        implements PlayerEvent, DebuggableEvent {

    public CampaignUntrackedEvent {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(campaignId, "campaignId");
    }

    @Override
    public UUID getPlayer() {
        return player;
    }

    @Override
    public String debugDescription() {
        return "campaign=%s".formatted(campaignId);
    }
}
