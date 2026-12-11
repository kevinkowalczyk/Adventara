package io.github.kevinkowalczyk.adventara.campaign.infrastructure.parser;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignRequirement;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignType;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Completion;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.exceptions.CampaignParseException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class YamlCampaignParserImplTest {

    private static final CampaignId CAMPAIGN_ID = CampaignId.of("main_story");
    private static final String CAMPAIGN_NAME = "Main Story";
    private static final String CAMPAIGN_DESCRIPTION = "The main campaign";
    private static final CampaignId REQUIRED_CAMPAIGN_ID = CampaignId.of("school_playtest");
    private static final QuestId FIRST_QUEST_NAME = QuestId.of("First Quest");
    private static final QuestId FINAL_QUEST_NAME = QuestId.of("Final Quest");
    private static final CampaignId NEXT_CAMPAIGN_ID = CampaignId.of("epilogue");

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
            Campaign campaign = parser.parse(campaignYaml);

            // Assert
            assertThat(campaign)
                    .as("complete YAML definitions should map to the campaign domain model")
                    .usingRecursiveComparison()
                    .isEqualTo(expectedCampaign());
        }

        @Test
        void createsQuestIdsForQuestReferences() {
            // SnakeYAML resolves the element type from the generic setter; without it the list would
            // silently hold Strings and fail much later with a ClassCastException.

            // Arrange
            InputStream campaignYaml = yaml("""
                    id: story
                    quests:
                      - first
                    completion:
                      final-quest: first
                    """);

            // Act
            Campaign campaign = parser.parse(campaignYaml);

            // Assert
            assertThat(campaign.getQuests()).first().isInstanceOf(QuestId.class).isEqualTo(QuestId.of("first"));
            assertThat(campaign.getCompletion().getFinalQuest()).isEqualTo(QuestId.of("first"));
        }

        @Test
        void createsCampaignIdsForIdNextCampaignsAndRequirements() {
            // SnakeYAML fills generic lists by reflection, so an element could silently be a String
            // (heap pollution) although the field is List<CampaignId>. Check every element at runtime.

            // Arrange
            InputStream campaignYaml = yaml("""
                    id: ashwood_alarm
                    requirements:
                      - type: CAMPAIGN_COMPLETED
                        campaign: prologue_arrival
                    next-campaigns:
                      - broken_banner
                      - hollow_below
                    """);

            // Act
            Campaign campaign = parser.parse(campaignYaml);

            // Assert
            assertThat(campaign.getId())
                    .isInstanceOf(CampaignId.class)
                    .isEqualTo(CampaignId.of("ashwood_alarm"));
            List<Object> nextCampaigns = new ArrayList<>(campaign.getNextCampaigns());
            assertThat(nextCampaigns)
                    .hasSize(2)
                    .allSatisfy(next -> assertThat(next).isInstanceOf(CampaignId.class))
                    .containsExactly(CampaignId.of("broken_banner"), CampaignId.of("hollow_below"));
            CampaignRequirement requirement = campaign.getRequirements().getFirst();
            assertThat(requirement.getType()).isEqualTo(CampaignType.CAMPAIGN_COMPLETED);
            assertThat((Object) requirement.getCampaign())
                    .isInstanceOf(CampaignId.class)
                    .isEqualTo(CampaignId.of("prologue_arrival"));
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
                    .isInstanceOf(CampaignParseException.class);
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
                    .isInstanceOf(CampaignParseException.class)
                    .hasMessageContaining("must not be empty");
        }

        @Test
        void throwsCampaignParseExceptionForABlankId() {
            // Arrange
            InputStream blankIdYaml = yaml("id: \" \"\nname: Blank id\n");

            // Act
            Throwable thrown = catchThrowable(() -> parser.parse(blankIdYaml));

            // Assert
            assertThat(thrown)
                    .as("a blank campaign id cannot be represented as a CampaignId")
                    .isInstanceOf(CampaignParseException.class);
        }
    }

    private InputStream yaml(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }

    private Campaign expectedCampaign() {
        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
        requirement.setCampaign(REQUIRED_CAMPAIGN_ID);

        Completion completion = new Completion();
        completion.setFinalQuest(FINAL_QUEST_NAME);

        Campaign campaign = new Campaign();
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
