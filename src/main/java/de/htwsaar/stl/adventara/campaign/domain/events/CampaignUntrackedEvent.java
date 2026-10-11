package de.htwsaar.stl.adventara.campaign.domain.events;

import de.htwsaar.stl.adventara.debug.DebuggableEvent;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import java.util.Objects;
import java.util.UUID;

/** Published after the player's tracked campaign is cleared. */
public record CampaignUntrackedEvent(UUID player, String campaignId)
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
