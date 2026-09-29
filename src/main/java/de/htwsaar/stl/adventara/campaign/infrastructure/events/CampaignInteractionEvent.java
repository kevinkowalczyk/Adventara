package de.htwsaar.stl.adventara.campaign.infrastructure.events;

import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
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
