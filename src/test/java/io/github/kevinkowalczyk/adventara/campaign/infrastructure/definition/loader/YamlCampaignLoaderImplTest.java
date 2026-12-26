package io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;

import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.config.CampaignConfig;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.definition.parser.YamlCampaignParserImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class YamlCampaignLoaderImplTest {

    private static final String CAMPAIGNS_DIRECTORY = "campaigns";
    private static final String FIRST_CAMPAIGN_FILE = "first.yml";
    private static final String SECOND_CAMPAIGN_FILE = "second.yaml";
    private static final String IGNORED_FILE = "ignored.txt";
    private static final String MISSING_CAMPAIGN_FILE = "missing.yml";
    private static final String MALFORMED_CAMPAIGN_FILE = "broken.yml";
    private static final String VALID_CAMPAIGN_FILE = "valid.yml";
    private static final CampaignId VALID_CAMPAIGN_ID = CampaignId.of("valid");
    private static final CampaignId FIRST_CAMPAIGN_ID = CampaignId.of("first");
    private static final CampaignId SECOND_CAMPAIGN_ID = CampaignId.of("second");
    private static final String FIRST_QUEST_NAME = "Quest One";
    private static final String SECOND_QUEST_NAME = "Quest Two";

    @TempDir
    Path dataFolder;

    private Path campaignsDirectory;
    private CampaignLoader loader;

    @BeforeEach
    void setUp() throws IOException {
        campaignsDirectory = Files.createDirectories(dataFolder.resolve(CAMPAIGNS_DIRECTORY));
        loader = new YamlCampaignLoaderImpl(new YamlCampaignParserImpl(), dataFolder);
    }

    @Nested
    class LoadAll {

        @Test
        void loadsYamlFilesInDeterministicOrder() throws IOException {
            // Arrange
            write(SECOND_CAMPAIGN_FILE,
                    """
                    id: %s
                    name: Second campaign
                    quests:
                      - %s
                    """.formatted(SECOND_CAMPAIGN_ID, SECOND_QUEST_NAME));
            write(FIRST_CAMPAIGN_FILE,
                    """
                    id: %s
                    name: First campaign
                    quests:
                      - %s
                    completion:
                      final-quest: %s
                    next-campaigns:
                      - %s
                    """.formatted(
                    FIRST_CAMPAIGN_ID,
                    FIRST_QUEST_NAME,
                    FIRST_QUEST_NAME,
                    SECOND_CAMPAIGN_ID
            ));
            write(IGNORED_FILE, "id: ignored");

            // Act
            List<CampaignConfig> campaigns = loader.loadAll(
                    List.of(SECOND_CAMPAIGN_FILE, IGNORED_FILE, FIRST_CAMPAIGN_FILE)
            );

            // Assert
            assertThat(campaigns)
                    .as("YAML campaign files should be loaded by their file name")
                    .extracting(CampaignConfig::getId)
                    .containsExactly(FIRST_CAMPAIGN_ID.value(), SECOND_CAMPAIGN_ID.value());
            assertThat(campaigns.getFirst().getCompletion().getFinalQuest())
                    .as("the completion definition should be mapped from YAML")
                    .isEqualTo(FIRST_QUEST_NAME);
            assertThat(campaigns.getFirst().getNextCampaigns())
                    .as("the following campaign should be mapped from YAML")
                    .containsExactly(SECOND_CAMPAIGN_ID.value());
        }

        @Test
        void continuesAfterAMalformedCampaign() throws IOException {
            // Arrange
            write(MALFORMED_CAMPAIGN_FILE, "id: [not valid");
            write(
                    VALID_CAMPAIGN_FILE,
                    "id: %s\nname: Valid campaign\nquests: []\n".formatted(VALID_CAMPAIGN_ID)
            );

            // Act
            List<CampaignConfig> campaigns = loader.loadAll(
                    List.of(MALFORMED_CAMPAIGN_FILE, VALID_CAMPAIGN_FILE)
            );

            // Assert
            assertThat(campaigns)
                    .as("a malformed file should not prevent valid campaigns from loading")
                    .extracting(CampaignConfig::getId)
                    .containsExactly(VALID_CAMPAIGN_ID.value());
        }

        @Test
        void leavesOutEmptyFiles() throws IOException {
            // Arrange
            write(FIRST_CAMPAIGN_FILE, "");
            write(VALID_CAMPAIGN_FILE, "id: %s\nname: Valid campaign\nquests: []\n".formatted(VALID_CAMPAIGN_ID));

            // Act
            List<CampaignConfig> campaigns = loader.loadAll(List.of(FIRST_CAMPAIGN_FILE, VALID_CAMPAIGN_FILE));

            // Assert
            assertThat(campaigns).extracting(CampaignConfig::getId).containsExactly(VALID_CAMPAIGN_ID.value());
        }

        @Test
        void returnsAnEmptyListForAMissingFolder() throws IOException {
            // Arrange
            Files.delete(campaignsDirectory);

            // Act
            List<CampaignConfig> campaigns = loader.loadAll(List.of());

            // Assert
            assertThat(campaigns).isEmpty();
        }

        @Test
        void propagatesIOExceptionWhenAConfiguredFileIsMissing() {
            // Act
            Throwable thrown = catchThrowable(() -> loader.loadAll(List.of(MISSING_CAMPAIGN_FILE)));

            // Assert
            assertThat(thrown)
                    .as("missing campaign files should be reported to the caller")
                    .isInstanceOf(IOException.class);
        }
    }

    private void write(String fileName, String content) throws IOException {
        Files.writeString(campaignsDirectory.resolve(fileName), content);
    }
}
