package de.htwsaar.stl.questplugin.campaign.infrastructure.service;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.infrastructure.cache.CampaignCache;
import de.htwsaar.stl.questplugin.campaign.infrastructure.database.CampaignDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CampaignServiceTest {

    private static final UUID PLAYER = UUID.fromString("65df69dc-8a9d-4e9f-9356-5826a52e00f2");
    private static final String STORY_CAMPAIGN_ID = "main_story";
    private static final String PLAYTEST_CAMPAIGN_ID = "school_playtest";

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
        when(campaignCache.get(PLAYER, STORY_CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.IN_PROGRESS));

        assertThat(campaignService.getCampaignStatus(PLAYER, STORY_CAMPAIGN_ID))
                .contains(CampaignStatus.IN_PROGRESS);
    }

    @Test
    void getCampaignStatus_ShouldReturnEmpty_WhenCampaignIsNotCached() {
        when(campaignCache.get(PLAYER, STORY_CAMPAIGN_ID)).thenReturn(Optional.empty());

        assertThat(campaignService.getCampaignStatus(PLAYER, STORY_CAMPAIGN_ID)).isEmpty();
    }

    @Test
    void updateStatus_ShouldUpdateCache() {
        campaignService.updateStatus(
                PLAYER,
                STORY_CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        );

        verify(campaignCache).put(
                PLAYER,
                STORY_CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        );
        verify(campaignDao, never()).setCampaignStatus(
                PLAYER,
                STORY_CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        );
    }

    @Test
    void addMissingCampaigns_ShouldPersistAndCacheLockedStatuses() {
        Campaign story = campaign(STORY_CAMPAIGN_ID);
        Campaign playtest = campaign(PLAYTEST_CAMPAIGN_ID);

        campaignService.addMissingCampaigns(PLAYER, List.of(story, playtest));

        verify(campaignDao).insertCampaignStatuses(
                PLAYER,
                List.of(STORY_CAMPAIGN_ID, PLAYTEST_CAMPAIGN_ID)
        );
        verify(campaignCache).putAll(PLAYER, java.util.Map.of(
                STORY_CAMPAIGN_ID, CampaignStatus.LOCKED,
                PLAYTEST_CAMPAIGN_ID, CampaignStatus.LOCKED
        ));
    }

    @Test
    void addMissingCampaigns_ShouldDoNothing_WhenCollectionIsEmpty() {
        campaignService.addMissingCampaigns(PLAYER, List.of());

        verifyNoInteractions(campaignDao, campaignCache, campaignRepository);
    }

    @Test
    void findMissingCampaigns_ShouldExcludeCachedCampaigns() {
        Campaign story = campaign(STORY_CAMPAIGN_ID);
        Campaign playtest = campaign(PLAYTEST_CAMPAIGN_ID);
        when(campaignRepository.findAll()).thenReturn(List.of(story, playtest));
        when(campaignCache.getAll(PLAYER)).thenReturn(java.util.Map.of(
                STORY_CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        ));

        assertThat(campaignService.findMissingCampaigns(PLAYER)).containsExactly(playtest);
    }

    @Test
    void getPlayableQuestNames_ShouldContainStandaloneAndInProgressCampaignQuests() {
        String standaloneQuest = "DailyChallenge";
        String activeQuest = "VillageTrial";
        String lockedQuest = "DragonHunt";
        Campaign activeCampaign = campaign(STORY_CAMPAIGN_ID);
        when(campaignRepository.getStandaloneQuestNames()).thenReturn(Set.of(standaloneQuest));
        when(campaignCache.getAll(PLAYER)).thenReturn(Map.of(
                STORY_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS,
                PLAYTEST_CAMPAIGN_ID, CampaignStatus.LOCKED
        ));
        when(campaignRepository.findById(STORY_CAMPAIGN_ID))
                .thenReturn(Optional.of(activeCampaign));
        when(campaignRepository.getQuestNames(STORY_CAMPAIGN_ID))
                .thenReturn(List.of(activeQuest));
        when(campaignRepository.getQuestNames(PLAYTEST_CAMPAIGN_ID))
                .thenReturn(List.of(lockedQuest));

        assertThat(campaignService.getPlayableQuestNames(PLAYER))
                .containsExactlyInAnyOrder(standaloneQuest, activeQuest)
                .doesNotContain(lockedQuest);
    }

    private Campaign campaign(String id) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        return campaign;
    }
}
