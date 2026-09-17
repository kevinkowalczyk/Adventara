package de.htwsaar.stl.questplugin.campaign.infrastructure.service;

import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CampaignQuestViewServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("ed19ffc5-45ca-4690-8467-931571a702c4");
    private static final String CAMPAIGN_ID = "main_story";
    private static final String OTHER_CAMPAIGN_ID = "side_story";
    private static final String FIRST_QUEST_NAME = "Meet the Mayor";
    private static final String SECOND_QUEST_NAME = "Defend the Village";
    private static final String STANDALONE_QUEST_NAME = "Daily Challenge";

    private CampaignService campaignService;
    private CampaignRepository campaignRepository;
    private QuestService questService;
    private QuestStatusService questStatusService;
    private CampaignQuestViewService viewService;

    @BeforeEach
    void setUp() {
        campaignService = mock(CampaignService.class);
        campaignRepository = mock(CampaignRepository.class);
        questService = mock(QuestService.class);
        questStatusService = mock(QuestStatusService.class);
        viewService = new CampaignQuestViewServiceImpl(
                campaignService,
                campaignRepository,
                questService,
                questStatusService
        );
    }

    @Test
    void getTrackedCampaignQuests_ShouldReturnOnlyCampaignQuestsWithCurrentStatuses() {
        // Arrange
        Quest firstQuest = quest(FIRST_QUEST_NAME);
        Quest secondQuest = quest(SECOND_QUEST_NAME);
        when(campaignService.getTrackedCampaign(PLAYER_ID)).thenReturn(Optional.of(CAMPAIGN_ID));
        when(campaignRepository.getQuestNames(CAMPAIGN_ID))
                .thenReturn(List.of(FIRST_QUEST_NAME, SECOND_QUEST_NAME));
        when(questService.getQuest(FIRST_QUEST_NAME)).thenReturn(firstQuest);
        when(questService.getQuest(SECOND_QUEST_NAME)).thenReturn(secondQuest);
        when(questStatusService.getQuestStatus(PLAYER_ID, FIRST_QUEST_NAME))
                .thenReturn(QuestStatus.ACTIVE);
        when(questStatusService.getQuestStatus(PLAYER_ID, SECOND_QUEST_NAME))
                .thenReturn(QuestStatus.LOCKED);

        // Act
        List<CampaignQuestView> questViews = viewService.getTrackedCampaignQuests(PLAYER_ID);

        // Assert
        assertThat(questViews)
                .as("quests of the tracked campaign with their current player statuses")
                .containsExactly(
                        new CampaignQuestView(firstQuest, QuestStatus.ACTIVE),
                        new CampaignQuestView(secondQuest, QuestStatus.LOCKED)
                );
        verify(questService, never()).getQuest(STANDALONE_QUEST_NAME);
        verify(campaignService, never()).trackCampaign(any(), any());
        verify(campaignService, never()).clearTrackedCampaign(any());
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verify(questStatusService, never()).updateStatus(any(), any(), any());
    }

    @Test
    void getTrackedCampaignQuests_ShouldReturnEmptyView_WhenNoCampaignIsTracked() {
        // Arrange
        when(campaignService.getTrackedCampaign(PLAYER_ID)).thenReturn(Optional.empty());

        // Act
        List<CampaignQuestView> questViews = viewService.getTrackedCampaignQuests(PLAYER_ID);

        // Assert
        assertThat(questViews)
                .as("campaign quest view without a tracked campaign")
                .isEmpty();
        verifyNoInteractions(campaignRepository, questService, questStatusService);
    }

    @Test
    void getTrackedCampaignQuests_ShouldReturnEmptyView_WhenCampaignHasNoQuests() {
        // Arrange
        when(campaignService.getTrackedCampaign(PLAYER_ID)).thenReturn(Optional.of(CAMPAIGN_ID));
        when(campaignRepository.getQuestNames(CAMPAIGN_ID)).thenReturn(List.of());

        // Act
        List<CampaignQuestView> questViews = viewService.getTrackedCampaignQuests(PLAYER_ID);

        // Assert
        assertThat(questViews)
                .as("valid view for a tracked campaign without quests")
                .isEmpty();
        verifyNoInteractions(questService, questStatusService);
    }

    @Test
    void getTrackedCampaignQuests_ShouldReflectMostRecentTrackingSelection() {
        // Arrange
        Quest firstQuest = quest(FIRST_QUEST_NAME);
        Quest secondQuest = quest(SECOND_QUEST_NAME);
        when(campaignService.getTrackedCampaign(PLAYER_ID))
                .thenReturn(Optional.of(CAMPAIGN_ID), Optional.of(OTHER_CAMPAIGN_ID));
        when(campaignRepository.getQuestNames(CAMPAIGN_ID)).thenReturn(List.of(FIRST_QUEST_NAME));
        when(campaignRepository.getQuestNames(OTHER_CAMPAIGN_ID)).thenReturn(List.of(SECOND_QUEST_NAME));
        when(questService.getQuest(FIRST_QUEST_NAME)).thenReturn(firstQuest);
        when(questService.getQuest(SECOND_QUEST_NAME)).thenReturn(secondQuest);
        when(questStatusService.getQuestStatus(PLAYER_ID, FIRST_QUEST_NAME))
                .thenReturn(QuestStatus.COMPLETED);
        when(questStatusService.getQuestStatus(PLAYER_ID, SECOND_QUEST_NAME))
                .thenReturn(QuestStatus.UNLOCKED);

        // Act
        List<CampaignQuestView> initialView = viewService.getTrackedCampaignQuests(PLAYER_ID);
        List<CampaignQuestView> switchedView = viewService.getTrackedCampaignQuests(PLAYER_ID);

        // Assert
        assertThat(initialView)
                .as("quest view before changing the tracked campaign")
                .containsExactly(new CampaignQuestView(firstQuest, QuestStatus.COMPLETED));
        assertThat(switchedView)
                .as("quest view after changing the tracked campaign")
                .containsExactly(new CampaignQuestView(secondQuest, QuestStatus.UNLOCKED));
    }

    private Quest quest(String questName) {
        Quest quest = new Quest();
        quest.setName(questName);
        return quest;
    }
}
