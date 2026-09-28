package de.htwsaar.stl.adventara.campaign.infrastructure.events;

import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerEvent;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Published when a locked campaign becomes available to a player. */
@Getter
@RequiredArgsConstructor
public class CampaignAvailableEvent implements PlayerEvent {

    private final UUID player;
    private final String campaignId;

}
