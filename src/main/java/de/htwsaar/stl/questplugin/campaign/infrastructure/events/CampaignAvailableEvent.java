package de.htwsaar.stl.questplugin.campaign.infrastructure.events;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

/** Published when a locked campaign becomes available to a player. */
@Getter
@RequiredArgsConstructor
public class CampaignAvailableEvent {

    private final UUID player;
    private final String campaignId;

}
