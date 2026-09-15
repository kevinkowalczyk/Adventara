package de.htwsaar.stl.questplugin.campaign.domain.loader;

import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.domain.parser.YamlCampaignParserImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class YamlCampaignLoaderImplTest {

    private static final String CAMPAIGNS_DIRECTORY = "campaigns";
    private static final String FIRST_CAMPAIGN_FILE = "first.yml";
    private static final String SECOND_CAMPAIGN_FILE = "second.yaml";
    private static final String IGNORED_FILE = "ignored.txt";
    private static final String MISSING_CAMPAIGN_FILE = "missing.yml";
    private static final String FIRST_CAMPAIGN_ID = "first";
    private static final String SECOND_CAMPAIGN_ID = "second";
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

    @Test
    void loadAll_ShouldLoadYamlFilesInDeterministicOrder() throws IOException {
        write(SECOND_CAMPAIGN_FILE, """
                id: %s
                name: Second campaign
                quests:
                  - %s
                """.formatted(SECOND_CAMPAIGN_ID, SECOND_QUEST_NAME));
        write(FIRST_CAMPAIGN_FILE, """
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

        List<Campaign> campaigns = loader.loadAll(
                List.of(SECOND_CAMPAIGN_FILE, IGNORED_FILE, FIRST_CAMPAIGN_FILE)
        );

        assertThat(campaigns).extracting(Campaign::getId)
                .containsExactly(FIRST_CAMPAIGN_ID, SECOND_CAMPAIGN_ID);
        assertThat(campaigns.getFirst().getCompletion().getFinalQuest()).isEqualTo(FIRST_QUEST_NAME);
        assertThat(campaigns.getFirst().getNextCampaigns()).containsExactly(SECOND_CAMPAIGN_ID);
    }

    @Test
    void loadAll_ShouldContinueAfterMalformedCampaign() throws IOException {
        write("broken.yml", "id: [not valid");
        write("valid.yml", "id: valid\nname: Valid campaign\nquests: []\n");

        List<Campaign> campaigns = loader.loadAll(List.of("broken.yml", "valid.yml"));

        assertThat(campaigns).extracting(Campaign::getId).containsExactly("valid");
    }

    @Test
    void loadAll_ShouldReturnEmptyList_WhenNoResourcesAreConfigured() throws IOException {
        assertThat(loader.loadAll(List.of())).isEmpty();
    }

    @Test
    void loadAll_ShouldPropagateIOException_WhenConfiguredFileIsMissing() {
        assertThatThrownBy(() -> loader.loadAll(List.of(MISSING_CAMPAIGN_FILE)))
                .isInstanceOf(IOException.class);
    }

    private void write(String fileName, String content) throws IOException {
        Files.writeString(campaignsDirectory.resolve(fileName), content);
    }
}
