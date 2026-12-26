package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignRequirement;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignType;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Completion;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignRequirementConfig;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CompletionConfig;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.List;
import org.junit.jupiter.api.Test;

class CampaignMapperTest {

    private final CampaignMapper mapper = new CampaignMapper();

    @Test
    void mapsEveryField() {
        // Arrange
        CampaignRequirementConfig requirement = new CampaignRequirementConfig();
        requirement.setType("CAMPAIGN_COMPLETED");
        requirement.setCampaign("prologue");
        CompletionConfig completion = new CompletionConfig();
        completion.setFinalQuest("last");
        CampaignConfig config = new CampaignConfig();
        config.setId("story");
        config.setName("Story");
        config.setDescription("A story");
        config.setRequirements(List.of(requirement));
        config.setQuests(List.of("first", "last"));
        config.setCompletion(completion);
        config.setNextCampaigns(List.of("sequel"));

        // Act
        Campaign campaign = mapper.map(config);

        // Assert
        assertThat(campaign).isEqualTo(new Campaign(CampaignId.of("story"), "Story", "A story",
                List.of(new CampaignRequirement(CampaignType.CAMPAIGN_COMPLETED, CampaignId.of("prologue"))),
                List.of(QuestId.of("first"), QuestId.of("last")), new Completion(QuestId.of("last")),
                List.of(CampaignId.of("sequel"))));
    }

    @Test
    void fillsInDefaultsForOmittedFields() {
        // Arrange
        CampaignConfig config = new CampaignConfig();
        config.setId("story");

        // Act
        Campaign campaign = mapper.map(config);

        // Assert
        assertThat(campaign.name()).as("the id stands in for a missing name").isEqualTo("story");
        assertThat(campaign.description()).isEmpty();
        assertThat(campaign.requirements()).isEmpty();
        assertThat(campaign.quests()).isEmpty();
        assertThat(campaign.nextCampaigns()).isEmpty();
        assertThat(campaign.finalQuest()).isEmpty();
    }
}
