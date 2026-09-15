package de.htwsaar.stl.questplugin.campaign.parser;

import de.htwsaar.stl.questplugin.campaign.exceptions.CampaignParseException;
import de.htwsaar.stl.questplugin.campaign.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.model.CampaignType;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class YamlCampaignParserImplTest {

    private final CampaignParser parser = new YamlCampaignParserImpl();

    @Test
    void parse_ShouldMapCompleteCampaignDefinition() {
        Campaign campaign = parser.parse(yaml("""
                id: main_story
                name: Main Story
                description: The main campaign
                requirements:
                  - type: CAMPAIGN_COMPLETED
                    campaign: school_playtest
                quests:
                  - First Quest
                  - Final Quest
                completion:
                  final-quest: Final Quest
                next-campaigns:
                  - epilogue
                """));

        assertThat(campaign.getId()).isEqualTo("main_story");
        assertThat(campaign.getName()).isEqualTo("Main Story");
        assertThat(campaign.getDescription()).isEqualTo("The main campaign");
        assertThat(campaign.getRequirements()).singleElement().satisfies(requirement -> {
            assertThat(requirement.getType()).isEqualTo(CampaignType.CAMPAIGN_COMPLETED);
            assertThat(requirement.getCampaign()).isEqualTo("school_playtest");
        });
        assertThat(campaign.getQuests()).containsExactly("First Quest", "Final Quest");
        assertThat(campaign.getCompletion().getFinalQuest()).isEqualTo("Final Quest");
        assertThat(campaign.getNextCampaigns()).containsExactly("epilogue");
    }

    @Test
    void parse_ShouldThrowCampaignParseException_WhenYamlIsMalformed() {
        assertThatThrownBy(() -> parser.parse(yaml("id: [invalid")))
                .isInstanceOf(CampaignParseException.class);
    }

    @Test
    void parse_ShouldThrowCampaignParseException_WhenDefinitionIsEmpty() {
        assertThatThrownBy(() -> parser.parse(yaml("")))
                .isInstanceOf(CampaignParseException.class)
                .hasMessageContaining("must not be empty");
    }

    private InputStream yaml(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}
