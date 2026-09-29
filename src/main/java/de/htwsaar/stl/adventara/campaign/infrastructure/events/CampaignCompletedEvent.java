package de.htwsaar.stl.adventara.campaign.infrastructure.events;

import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Published after a player completes an in-progress campaign. */
@Getter
@RequiredArgsConstructor
public class CampaignCompletedEvent implements PlayerEvent {

    private final UUID player;
    private final String campaignId;

}
