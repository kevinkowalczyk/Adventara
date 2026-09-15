package de.htwsaar.stl.questplugin.campaign;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.campaign.domain.YamlCampaignRepositoryImpl;
import de.htwsaar.stl.questplugin.campaign.domain.exceptions.CampaignException;
import de.htwsaar.stl.questplugin.campaign.domain.loader.CampaignLoader;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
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

    private static final String STORY_CAMPAIGN_ID = "story";
    private static final String FIRST_CAMPAIGN_ID = "first";
    private static final String SECOND_CAMPAIGN_ID = "second";
    private static final String STORY_CAMPAIGN_FILE = "story.yml";
    private static final String CAMPAIGNS_FILE = "campaigns.yml";
    private static final String CAMPAIGN_QUEST_NAME = "Campaign Quest";
    private static final String STANDALONE_QUEST_NAME = "Standalone Quest";
    private static final String UNKNOWN_ID = "missing";

    @Mock
    private CampaignLoader campaignLoader;

    @Mock
    private QuestService questService;

    @Test
    void constructor_ShouldBuildCampaignAndQuestIndexes() throws IOException {
        stubQuests();
        Campaign campaign = campaign(STORY_CAMPAIGN_ID, CAMPAIGN_QUEST_NAME);
        when(campaignLoader.loadAll(List.of(STORY_CAMPAIGN_FILE))).thenReturn(List.of(campaign));

        CampaignRepository repository = new YamlCampaignRepositoryImpl(
                campaignLoader,
                questService,
                List.of(STORY_CAMPAIGN_FILE)
        );

        assertThat(repository.findById(STORY_CAMPAIGN_ID)).containsSame(campaign);
        assertThat(repository.findAll()).containsExactly(campaign);
        assertThat(repository.getQuestNames(STORY_CAMPAIGN_ID)).containsExactly(CAMPAIGN_QUEST_NAME);
        assertThat(repository.findCampaignIdForQuest(CAMPAIGN_QUEST_NAME)).contains(STORY_CAMPAIGN_ID);
        assertThat(repository.getStandaloneQuestNames()).containsExactly(STANDALONE_QUEST_NAME);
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

        assertThat(repository.findById(UNKNOWN_ID)).isEmpty();
        assertThat(repository.getQuestNames(UNKNOWN_ID)).isEmpty();
        assertThat(repository.findCampaignIdForQuest(UNKNOWN_ID)).isEmpty();
    }

    @Test
    void constructor_ShouldRejectQuestAssignedToMultipleCampaigns() throws IOException {
        Campaign first = campaign(FIRST_CAMPAIGN_ID, CAMPAIGN_QUEST_NAME);
        Campaign second = campaign(SECOND_CAMPAIGN_ID, CAMPAIGN_QUEST_NAME);
        when(campaignLoader.loadAll(List.of(CAMPAIGNS_FILE))).thenReturn(List.of(first, second));

        assertThatThrownBy(() -> new YamlCampaignRepositoryImpl(
                campaignLoader,
                questService,
                List.of(CAMPAIGNS_FILE)
        )).isInstanceOf(CampaignException.class)
                .hasMessageContaining("belongs to multiple campaigns");
    }

    @Test
    void constructor_ShouldWrapLoaderIOException() throws IOException {
        IOException cause = new IOException("disk unavailable");
        when(campaignLoader.loadAll(List.of(STORY_CAMPAIGN_FILE))).thenThrow(cause);

        assertThatThrownBy(() -> new YamlCampaignRepositoryImpl(
                campaignLoader,
                questService,
                List.of(STORY_CAMPAIGN_FILE)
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
                CAMPAIGN_QUEST_NAME, new Quest(),
                STANDALONE_QUEST_NAME, new Quest()
        ));
    }
}
