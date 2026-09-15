package de.htwsaar.stl.questplugin.campaign.domain.model;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter @Setter
public class Campaign {

    private String id;
    private String name;
    private String description;

    private List<CampaignRequirement> requirements;

    // final quest
    private Completion completion;

    // names of quests
    private List<String> quests;

    // ids of next campaigns
    private List<String> nextCampaigns;

}
