package de.htwsaar.stl.questplugin.campaign.infrastructure.events;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.UUID;

@Getter
@RequiredArgsConstructor
public class CampaignAvailableEvent {

    private final UUID player;
    private final String campaignId;

}