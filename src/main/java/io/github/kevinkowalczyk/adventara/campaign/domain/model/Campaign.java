package io.github.kevinkowalczyk.adventara.campaign.domain.model;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Static definition of a campaign loaded from configuration.
 * The player's status and quest progress are stored separately.
 */
@Getter @Setter
public class Campaign {

    private CampaignId id;
    private String name;
    private String description;

    private List<CampaignRequirement> requirements;

    /** Defines when this campaign is considered complete. */
    private Completion completion;

    /** Names of quests that are part of this campaign. */
    private List<QuestId> quests;

    /** Campaign ids that can conceptually follow this campaign. */
    private List<CampaignId> nextCampaigns;

}
