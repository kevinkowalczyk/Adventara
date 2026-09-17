package de.htwsaar.stl.questplugin.campaign.infrastructure.events;

import de.htwsaar.stl.questplugin.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Represents a player's interaction with a campaign in the user interface. */
@Getter
@RequiredArgsConstructor
public class CampaignInteractionEvent implements PlayerEvent {

    private final UUID player;
    private final String campaignId;

}
