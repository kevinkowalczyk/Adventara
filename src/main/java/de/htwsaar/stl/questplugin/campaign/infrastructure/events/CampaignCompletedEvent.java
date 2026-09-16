package de.htwsaar.stl.questplugin.campaign.infrastructure.events;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Published after a player completes an in-progress campaign. */
@Getter
@RequiredArgsConstructor
public class CampaignCompletedEvent {

    private final UUID player;
    private final String campaignId;

}
