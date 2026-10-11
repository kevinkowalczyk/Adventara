package de.htwsaar.stl.adventara.campaign.infrastructure.service;

import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CampaignServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00f2");
    private static final String STORY_CAMPAIGN_ID = "main_story";
    private static final String PLAYTEST_CAMPAIGN_ID = "school_playtest";
    private static final String STANDALONE_QUEST_NAME = "DailyChallenge";
    private static final String IN_PROGRESS_QUEST_NAME = "VillageTrial";
    private static final String LOCKED_CAMPAIGN_QUEST_NAME = "DragonHunt";

    private CampaignCache campaignCache;
    private CampaignRepository campaignRepository;
    private CampaignService campaignService;

    @BeforeEach
    void setUp() {
        campaignCache = mock(CampaignCache.class);
        campaignRepository = mock(CampaignRepository.class);
        campaignService = new CampaignServiceImpl(campaignCache, campaignRepository);
    }

    @Test
    void getPlayableQuestNames_ShouldContainStandaloneAndInProgressCampaignQuests() {
        // Arrange
        Campaign inProgressCampaign = campaign(STORY_CAMPAIGN_ID);
        when(campaignRepository.getStandaloneQuestNames()).thenReturn(Set.of(STANDALONE_QUEST_NAME));
        when(campaignCache.getAll(PLAYER_ID)).thenReturn(Map.of(
                STORY_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS,
                PLAYTEST_CAMPAIGN_ID, CampaignStatus.LOCKED
        ));
        when(campaignRepository.findById(STORY_CAMPAIGN_ID))
                .thenReturn(Optional.of(inProgressCampaign));
        when(campaignRepository.getQuestKeys(STORY_CAMPAIGN_ID))
                .thenReturn(List.of(IN_PROGRESS_QUEST_NAME));
        when(campaignRepository.getQuestKeys(PLAYTEST_CAMPAIGN_ID))
                .thenReturn(List.of(LOCKED_CAMPAIGN_QUEST_NAME));

        // Act
        Set<String> playableQuestNames = campaignService.getPlayableQuestNames(PLAYER_ID);

        // Assert
        assertThat(playableQuestNames)
                .as("only standalone and in-progress campaign quests should be playable")
                .containsExactlyInAnyOrder(STANDALONE_QUEST_NAME, IN_PROGRESS_QUEST_NAME)
                .doesNotContain(LOCKED_CAMPAIGN_QUEST_NAME);
    }

    private Campaign campaign(String id) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        return campaign;
    }
}
