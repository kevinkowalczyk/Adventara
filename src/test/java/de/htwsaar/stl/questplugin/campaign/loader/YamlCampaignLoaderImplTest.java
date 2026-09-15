package de.htwsaar.stl.questplugin.campaign.loader;

import de.htwsaar.stl.questplugin.campaign.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.parser.YamlCampaignParserImpl;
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

    @TempDir
    Path dataFolder;

    private Path campaignsDirectory;
    private CampaignLoader loader;

    @BeforeEach
    void setUp() throws IOException {
        campaignsDirectory = Files.createDirectories(dataFolder.resolve("campaigns"));
        loader = new YamlCampaignLoaderImpl(new YamlCampaignParserImpl(), dataFolder);
    }

    @Test
    void loadAll_ShouldLoadYamlFilesInDeterministicOrder() throws IOException {
        write("second.yaml", """
                id: second
                name: Second campaign
                quests:
                  - Quest Two
                """);
        write("first.yml", """
                id: first
                name: First campaign
                quests:
                  - Quest One
                completion:
                  final-quest: Quest One
                next-campaigns:
                  - second
                """);
        write("ignored.txt", "id: ignored");

        List<Campaign> campaigns = loader.loadAll(
                List.of("second.yaml", "ignored.txt", "first.yml")
        );

        assertThat(campaigns).extracting(Campaign::getId).containsExactly("first", "second");
        assertThat(campaigns.getFirst().getCompletion().getFinalQuest()).isEqualTo("Quest One");
        assertThat(campaigns.getFirst().getNextCampaigns()).containsExactly("second");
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
        assertThatThrownBy(() -> loader.loadAll(List.of("missing.yml")))
                .isInstanceOf(IOException.class);
    }

    private void write(String fileName, String content) throws IOException {
        Files.writeString(campaignsDirectory.resolve(fileName), content);
    }
}
