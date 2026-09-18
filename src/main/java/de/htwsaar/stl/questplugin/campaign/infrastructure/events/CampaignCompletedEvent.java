package de.htwsaar.stl.questplugin.campaign.infrastructure.events;

import de.htwsaar.stl.questplugin.events.PlayerEvent;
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
