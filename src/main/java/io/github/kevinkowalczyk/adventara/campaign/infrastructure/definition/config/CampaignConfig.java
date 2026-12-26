package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.FileDefinitionConfig;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/** Raw content of one campaign file; IDs and types stay strings until they are validated. */
@Getter @Setter
public class CampaignConfig extends FileDefinitionConfig {
    private String id;
    private String name;
    private String description;
    private List<CampaignRequirementConfig> requirements;
    private List<String> quests;
    private CompletionConfig completion;
    private List<String> nextCampaigns;
}
