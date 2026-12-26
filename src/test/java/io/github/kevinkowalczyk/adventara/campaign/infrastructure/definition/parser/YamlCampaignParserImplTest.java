package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.parser;


import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignRequirementConfig;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CompletionConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionParseException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class YamlCampaignParserImplTest {

    private static final String CAMPAIGN_ID = "main_story";
    private static final String CAMPAIGN_NAME = "Main Story";
    private static final String CAMPAIGN_DESCRIPTION = "The main campaign";
    private static final String REQUIRED_CAMPAIGN_ID = "school_playtest";
    private static final String FIRST_QUEST_NAME = "First Quest";
    private static final String FINAL_QUEST_NAME = "Final Quest";
    private static final String NEXT_CAMPAIGN_ID = "epilogue";

    private final CampaignParser parser = new YamlCampaignParserImpl();

    @Nested
    class Mapping {

        @Test
        void mapsACompleteCampaignDefinition() {
            // Arrange
            InputStream campaignYaml = yaml("""
                    id: %s
                    name: %s
                    description: %s
                    requirements:
                      - type: CAMPAIGN_COMPLETED
                        campaign: %s
                    quests:
                      - %s
                      - %s
                    completion:
                      final-quest: %s
                    next-campaigns:
                      - %s
                    """.formatted(
                    CAMPAIGN_ID,
                    CAMPAIGN_NAME,
                    CAMPAIGN_DESCRIPTION,
                    REQUIRED_CAMPAIGN_ID,
                    FIRST_QUEST_NAME,
                    FINAL_QUEST_NAME,
                    FINAL_QUEST_NAME,
                    NEXT_CAMPAIGN_ID
            ));

            // Act
            CampaignConfig campaign = parser.parse(campaignYaml);

            // Assert
            assertThat(campaign)
                    .as("every field of the definition should be read")
                    .usingRecursiveComparison()
                    .isEqualTo(expectedCampaign());
        }

        @Test
        void keepsUnknownTypesAndBlankIdsForValidation() {
            // Arrange
            InputStream campaignYaml = yaml("""
                    id: " "
                    requirements:
                      - type: REACH_LEVEL
                    """);

            // Act
            CampaignConfig campaign = parser.parse(campaignYaml);

            // Assert
            assertThat(campaign.getId()).isBlank();
            assertThat(campaign.getRequirements().getFirst().getType()).isEqualTo("REACH_LEVEL");
            assertThat(campaign.getRequirements().getFirst().getCampaign()).isNull();
        }
    }

    @Nested
    class Errors {

        @Test
        void throwsCampaignParseExceptionForMalformedYaml() {
            // Arrange
            InputStream malformedYaml = yaml("id: [invalid");

            // Act
            Throwable thrown = catchThrowable(() -> parser.parse(malformedYaml));

            // Assert
            assertThat(thrown)
                    .as("malformed YAML should not produce a partial campaign")
                    .isInstanceOf(DefinitionParseException.class);
        }

        @Test
        void throwsCampaignParseExceptionForAnEmptyDefinition() {
            // Arrange
            InputStream emptyYaml = yaml("");

            // Act
            Throwable thrown = catchThrowable(() -> parser.parse(emptyYaml));

            // Assert
            assertThat(thrown)
                    .as("an empty document should not be accepted as a campaign")
                    .isInstanceOf(DefinitionParseException.class)
                    .hasMessageContaining("must not be empty");
        }
    }

    private InputStream yaml(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    private CampaignConfig expectedCampaign() {
        CampaignRequirementConfig requirement = new CampaignRequirementConfig();
        requirement.setType("CAMPAIGN_COMPLETED");
        requirement.setCampaign(REQUIRED_CAMPAIGN_ID);

        CompletionConfig completion = new CompletionConfig();
        completion.setFinalQuest(FINAL_QUEST_NAME);

        CampaignConfig campaign = new CampaignConfig();
        campaign.setId(CAMPAIGN_ID);
        campaign.setName(CAMPAIGN_NAME);
        campaign.setDescription(CAMPAIGN_DESCRIPTION);
        campaign.setRequirements(List.of(requirement));
        campaign.setQuests(List.of(FIRST_QUEST_NAME, FINAL_QUEST_NAME));
        campaign.setCompletion(completion);
        campaign.setNextCampaigns(List.of(NEXT_CAMPAIGN_ID));
        return campaign;
    }
}
