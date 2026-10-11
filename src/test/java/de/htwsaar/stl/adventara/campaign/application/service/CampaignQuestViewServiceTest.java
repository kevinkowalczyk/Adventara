package de.htwsaar.stl.adventara.campaign.application.service;

import de.htwsaar.stl.adventara.campaign.application.port.inbound.CampaignQuestViewService;
import de.htwsaar.stl.adventara.campaign.application.model.CampaignQuestView;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestStatusQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CampaignQuestViewServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("ed19ffc5-45ca-4690-8467-931571a702c4");
    private static final String CAMPAIGN_ID = "main_story";
    private static final String OTHER_CAMPAIGN_ID = "side_story";
    private static final String FIRST_QUEST_NAME = "Meet the Mayor";
    private static final String SECOND_QUEST_NAME = "Defend the Village";
    private static final String STANDALONE_QUEST_NAME = "Daily Challenge";

    private PlayerCampaignStateReader campaignState;
    private CampaignRepository campaignRepository;
    private QuestCatalogQuery questService;
    private QuestStatusQuery questStatusService;
    private CampaignQuestViewService viewService;

    @BeforeEach
    void setUp() {
        campaignState = mock(PlayerCampaignStateReader.class);
        campaignRepository = mock(CampaignRepository.class);
        questService = mock(QuestCatalogQuery.class);
        questStatusService = mock(QuestStatusQuery.class);
        viewService = new CampaignQuestViewServiceImpl(
                campaignState,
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
        when(campaignState.getTrackedCampaign(PLAYER_ID)).thenReturn(Optional.of(CAMPAIGN_ID));
        when(campaignRepository.getQuestKeys(CAMPAIGN_ID))
                .thenReturn(List.of(FIRST_QUEST_NAME, SECOND_QUEST_NAME));
        when(questService.getQuest(FIRST_QUEST_NAME)).thenReturn(Optional.of(firstQuest));
        when(questService.getQuest(SECOND_QUEST_NAME)).thenReturn(Optional.of(secondQuest));
        when(questStatusService.statusOf(PLAYER_ID, FIRST_QUEST_NAME))
                .thenReturn(Optional.of(QuestStatus.ACTIVE));
        when(questStatusService.statusOf(PLAYER_ID, SECOND_QUEST_NAME))
                .thenReturn(Optional.of(QuestStatus.LOCKED));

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
    }

    @Test
    void getTrackedCampaignQuests_ShouldReturnEmptyView_WhenNoCampaignIsTracked() {
        // Arrange
        when(campaignState.getTrackedCampaign(PLAYER_ID)).thenReturn(Optional.empty());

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
        when(campaignState.getTrackedCampaign(PLAYER_ID)).thenReturn(Optional.of(CAMPAIGN_ID));
        when(campaignRepository.getQuestKeys(CAMPAIGN_ID)).thenReturn(List.of());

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
        when(campaignState.getTrackedCampaign(PLAYER_ID))
                .thenReturn(Optional.of(CAMPAIGN_ID), Optional.of(OTHER_CAMPAIGN_ID));
        when(campaignRepository.getQuestKeys(CAMPAIGN_ID)).thenReturn(List.of(FIRST_QUEST_NAME));
        when(campaignRepository.getQuestKeys(OTHER_CAMPAIGN_ID)).thenReturn(List.of(SECOND_QUEST_NAME));
        when(questService.getQuest(FIRST_QUEST_NAME)).thenReturn(Optional.of(firstQuest));
        when(questService.getQuest(SECOND_QUEST_NAME)).thenReturn(Optional.of(secondQuest));
        when(questStatusService.statusOf(PLAYER_ID, FIRST_QUEST_NAME))
                .thenReturn(Optional.of(QuestStatus.COMPLETED));
        when(questStatusService.statusOf(PLAYER_ID, SECOND_QUEST_NAME))
                .thenReturn(Optional.of(QuestStatus.UNLOCKED));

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
        return Quest.builder()
                .name(questName)
                .build();
    }
}
