package de.htwsaar.stl.questplugin.campaign.domain.model;

import lombok.Getter;
import lombok.Setter;

/** A requirement that must be fulfilled before a campaign becomes available. */
@Getter @Setter
public class CampaignRequirement {

    private CampaignType type;
    private String campaign;

}
