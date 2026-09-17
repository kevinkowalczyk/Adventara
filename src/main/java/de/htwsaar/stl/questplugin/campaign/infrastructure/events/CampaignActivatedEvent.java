package de.htwsaar.stl.questplugin.campaign.infrastructure.events;

import de.htwsaar.stl.questplugin.events.PlayerEvent;
import de.htwsaar.stl.questplugin.debug.DebuggableEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Published after a player successfully starts an available campaign. */
@Getter
@RequiredArgsConstructor
public class CampaignActivatedEvent implements PlayerEvent, DebuggableEvent {

    private final UUID player;
    private final String campaignId;

    @Override
    public String debugDescription() {
        return "campaign=%s".formatted(campaignId);
    }

}
