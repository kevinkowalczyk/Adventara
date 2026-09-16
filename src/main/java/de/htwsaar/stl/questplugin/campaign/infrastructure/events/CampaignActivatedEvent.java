package de.htwsaar.stl.questplugin.campaign.infrastructure.events;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Published after a player successfully starts an available campaign. */
@Getter
@RequiredArgsConstructor
public class CampaignActivatedEvent {

    private final UUID player;
    private final String campaignId;

}
