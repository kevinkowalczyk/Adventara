package de.htwsaar.stl.questplugin.campaign;

import de.htwsaar.stl.questplugin.campaign.exceptions.CampaignException;
import de.htwsaar.stl.questplugin.campaign.loader.CampaignLoader;
import de.htwsaar.stl.questplugin.campaign.model.Campaign;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class YamlCampaignRepositoryImplTest {

    @Mock
    private CampaignLoader campaignLoader;

    @Mock
    private QuestService questService;

    @Test
    void constructor_ShouldBuildCampaignAndQuestIndexes() throws IOException {
        stubQuests();
        Campaign campaign = campaign("story", "Campaign Quest");
        when(campaignLoader.loadAll(List.of("story.yml"))).thenReturn(List.of(campaign));

        CampaignRepository repository = new YamlCampaignRepositoryImpl(
                campaignLoader,
                questService,
                List.of("story.yml")
        );

        assertThat(repository.findById("story")).containsSame(campaign);
        assertThat(repository.getQuestNames("story")).containsExactly("Campaign Quest");
        assertThat(repository.findCampaignIdForQuest("Campaign Quest")).contains("story");
        assertThat(repository.getStandaloneQuestNames()).containsExactly("Standalone Quest");
    }

    @Test
    void queries_ShouldReturnEmptyResults_WhenEntriesDoNotExist() throws IOException {
        stubQuests();
        when(campaignLoader.loadAll(List.of())).thenReturn(List.of());

        CampaignRepository repository = new YamlCampaignRepositoryImpl(
                campaignLoader,
                questService,
                List.of()
        );

        assertThat(repository.findById("missing")).isEmpty();
        assertThat(repository.getQuestNames("missing")).isEmpty();
        assertThat(repository.findCampaignIdForQuest("missing")).isEmpty();
    }

    @Test
    void constructor_ShouldRejectQuestAssignedToMultipleCampaigns() throws IOException {
        Campaign first = campaign("first", "Campaign Quest");
        Campaign second = campaign("second", "Campaign Quest");
        when(campaignLoader.loadAll(List.of("campaigns.yml"))).thenReturn(List.of(first, second));

        assertThatThrownBy(() -> new YamlCampaignRepositoryImpl(
                campaignLoader,
                questService,
                List.of("campaigns.yml")
        )).isInstanceOf(CampaignException.class)
                .hasMessageContaining("belongs to multiple campaigns");
    }

    @Test
    void constructor_ShouldWrapLoaderIOException() throws IOException {
        IOException cause = new IOException("disk unavailable");
        when(campaignLoader.loadAll(List.of("story.yml"))).thenThrow(cause);

        assertThatThrownBy(() -> new YamlCampaignRepositoryImpl(
                campaignLoader,
                questService,
                List.of("story.yml")
        )).isInstanceOf(CampaignException.class)
                .hasCause(cause);
    }

    private Campaign campaign(String id, String... questNames) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        campaign.setQuests(List.of(questNames));
        return campaign;
    }

    private void stubQuests() {
        when(questService.getAllQuests()).thenReturn(Map.of(
                "Campaign Quest", new Quest(),
                "Standalone Quest", new Quest()
        ));
    }
}
