package de.htwsaar.stl.adventara.campaign.infrastructure.service;

import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCache;
import de.htwsaar.stl.adventara.campaign.infrastructure.database.CampaignDao;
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

    private CampaignDao campaignDao;
    private CampaignCache campaignCache;
    private CampaignRepository campaignRepository;
    private CampaignService campaignService;

    @BeforeEach
    void setUp() {
        campaignDao = mock(CampaignDao.class);
        campaignCache = mock(CampaignCache.class);
        campaignRepository = mock(CampaignRepository.class);
        campaignService = new CampaignServiceImpl(campaignDao, campaignCache, campaignRepository);
    }

    @Test
    void getCampaignStatus_ShouldReturnCachedStatus() {
        // Arrange
        when(campaignCache.get(PLAYER_ID, STORY_CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.IN_PROGRESS));

        // Act
        Optional<CampaignStatus> status = campaignService.getCampaignStatus(
                PLAYER_ID,
                STORY_CAMPAIGN_ID
        );

        // Assert
        assertThat(status)
                .contains(CampaignStatus.IN_PROGRESS);
    }

    @Test
    void getCampaignStatus_ShouldReturnEmpty_WhenCampaignIsNotCached() {
        // Arrange
        when(campaignCache.get(PLAYER_ID, STORY_CAMPAIGN_ID)).thenReturn(Optional.empty());

        // Act
        Optional<CampaignStatus> status = campaignService.getCampaignStatus(
                PLAYER_ID,
                STORY_CAMPAIGN_ID
        );

        // Assert
        assertThat(status).isEmpty();
    }

    @Test
    void updateStatus_ShouldUpdateCache() {
        // Act
        campaignService.updateStatus(
                PLAYER_ID,
                STORY_CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        );

        // Assert
        verify(campaignCache).put(
                PLAYER_ID,
                STORY_CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        );
        verify(campaignDao, never()).setCampaignStatus(
                PLAYER_ID,
                STORY_CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        );
    }

    @Test
    void getTrackedCampaign_ShouldReturnCachedSelection() {
        // Arrange
        when(campaignCache.getTrackedCampaign(PLAYER_ID))
                .thenReturn(Optional.of(STORY_CAMPAIGN_ID));

        // Act
        Optional<String> trackedCampaignId = campaignService.getTrackedCampaign(PLAYER_ID);

        // Assert
        assertThat(trackedCampaignId).contains(STORY_CAMPAIGN_ID);
    }

    @Test
    void trackCampaign_ShouldUpdateCacheWithoutChangingCampaignStatus() {
        // Act
        campaignService.trackCampaign(PLAYER_ID, STORY_CAMPAIGN_ID);

        // Assert
        verify(campaignCache).setTrackedCampaign(PLAYER_ID, STORY_CAMPAIGN_ID);
        verify(campaignCache, never()).put(
                PLAYER_ID,
                STORY_CAMPAIGN_ID,
                CampaignStatus.IN_PROGRESS
        );
    }

    @Test
    void clearTrackedCampaign_ShouldUpdateCache() {
        // Act
        campaignService.clearTrackedCampaign(PLAYER_ID);

        // Assert
        verify(campaignCache).clearTrackedCampaign(PLAYER_ID);
    }

    @Test
    void addMissingCampaigns_ShouldPersistAndCacheLockedStatuses() {
        // Arrange
        Campaign storyCampaign = campaign(STORY_CAMPAIGN_ID);
        Campaign playtestCampaign = campaign(PLAYTEST_CAMPAIGN_ID);

        // Act
        campaignService.addMissingCampaigns(
                PLAYER_ID,
                List.of(storyCampaign, playtestCampaign)
        );

        // Assert
        verify(campaignDao).insertCampaignStatuses(
                PLAYER_ID,
                List.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID)
        );
        verify(campaignCache).putAll(PLAYER_ID, Map.of(
                STORY_CAMPAIGN_ID, CampaignStatus.LOCKED,
                PLAYTEST_CAMPAIGN_ID, CampaignStatus.LOCKED
        ));
    }

    @Test
    void addMissingCampaigns_ShouldDoNothing_WhenCollectionIsEmpty() {
        // Act
        campaignService.addMissingCampaigns(PLAYER_ID, List.of());

        // Assert
        verifyNoInteractions(campaignDao, campaignCache, campaignRepository);
    }

    @Test
    void findMissingCampaigns_ShouldExcludeCachedCampaigns() {
        // Arrange
        Campaign storyCampaign = campaign(STORY_CAMPAIGN_ID);
        Campaign playtestCampaign = campaign(PLAYTEST_CAMPAIGN_ID);
        when(campaignRepository.findAll()).thenReturn(List.of(storyCampaign, playtestCampaign));
        when(campaignCache.getAll(PLAYER_ID)).thenReturn(Map.of(
                STORY_CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        ));

        // Act
        var missingCampaigns = campaignService.findMissingCampaigns(PLAYER_ID);

        // Assert
        assertThat(missingCampaigns)
                .as("already cached campaign statuses should not be initialized again")
                .containsExactly(playtestCampaign);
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

    @Test
    void getCampaignsWithStatus_ShouldExcludeOtherStatuses() {
        // Arrange
        Campaign runningCampaign = campaign(STORY_CAMPAIGN_ID);
        when(campaignCache.getAll(PLAYER_ID)).thenReturn(Map.of(
                STORY_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS,
                PLAYTEST_CAMPAIGN_ID, CampaignStatus.LOCKED
        ));
        when(campaignRepository.findById(STORY_CAMPAIGN_ID)).thenReturn(Optional.of(runningCampaign));

        // Act
        List<Campaign> running = campaignService.getCampaignsWithStatus(
                PLAYER_ID, CampaignStatus.IN_PROGRESS);

        // Assert
        assertThat(running)
                .as("only campaigns with the requested status should be returned")
                .containsExactly(runningCampaign);
        verify(campaignRepository, never()).findById(PLAYTEST_CAMPAIGN_ID);
    }

    private Campaign campaign(String id) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        return campaign;
    }
}
