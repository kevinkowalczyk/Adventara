package de.htwsaar.stl.adventara.campaign.infrastructure.listener;

import static org.mockito.Mockito.*;
import static org.mockito.Mockito.mock;

import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.domain.model.Completion;
import de.htwsaar.stl.adventara.campaign.infrastructure.CampaignLifecycleService;
import de.htwsaar.stl.adventara.campaign.infrastructure.events.CampaignInteractionEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestCompletedEvent;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import java.util.Optional;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class CampaignListenerTest {

    private static final UUID PLAYER_ID = UUID.fromString("b4b5a173-bbe5-42cc-9ff3-dd5946eb688c");
    private static final String CAMPAIGN_ID = "school_playtest";
    private static final String FINAL_QUEST = "VillageTrial";
    private static final String REGULAR_QUEST = "MeetTheTeacher";
    private static final String STANDALONE_QUEST = "DailyChallenge";

    private CampaignLifecycleService lifecycleService;
    private CampaignService campaignService;
    private CampaignRepository campaignRepository;
    private EventBus eventBus;
    private CampaignListener listener;

    @BeforeEach
    void setUp() {
        lifecycleService = mock(CampaignLifecycleService.class);
        campaignService = mock(CampaignService.class);
        campaignRepository = mock(CampaignRepository.class);
        eventBus = new EventBus();
        listener = new CampaignListener(mock(DomainEventSubscriptions.class),
                lifecycleService,
                campaignService,
                campaignRepository
        );
        eventBus.register(listener);
    }

    @AfterEach
    void tearDown() {
        eventBus.unregister(listener);
    }

    @Test
    void completedFinalQuest_ShouldCompleteItsCampaign() {
        // Arrange
        Campaign campaign = campaignWithFinalQuest(FINAL_QUEST);
        when(campaignRepository.findCampaignIdForQuest(FINAL_QUEST))
                .thenReturn(Optional.of(CAMPAIGN_ID));
        when(campaignRepository.findById(CAMPAIGN_ID)).thenReturn(Optional.of(campaign));

        // Act
        eventBus.post(completedQuest(FINAL_QUEST));

        // Assert
        verify(lifecycleService).completeCampaign(PLAYER_ID, CAMPAIGN_ID);
    }

    @Test
    void campaignInteraction_ShouldSelectCampaignForTracking() {
        // Arrange
        when(campaignService.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.IN_PROGRESS));

        // Act
        eventBus.post(campaignInteraction());

        // Assert
        verify(lifecycleService).selectCampaign(PLAYER_ID, CAMPAIGN_ID);
        verify(lifecycleService, never()).activateCampaign(any(), anyString());
    }

    @Test
    void campaignInteraction_ShouldActivateAvailableCampaign() {
        // Arrange
        when(campaignService.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.AVAILABLE));

        // Act
        eventBus.post(campaignInteraction());

        // Assert
        verify(lifecycleService).activateCampaign(PLAYER_ID, CAMPAIGN_ID);
        verify(lifecycleService, never()).selectCampaign(any(), anyString());
    }

    @ParameterizedTest
    @EnumSource(value = CampaignStatus.class, names = {"LOCKED", "COMPLETED"})
    void campaignInteraction_ShouldIgnoreNonInteractiveCampaignStatus(CampaignStatus status) {
        // Arrange
        when(campaignService.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(status));

        // Act
        eventBus.post(campaignInteraction());

        // Assert
        verifyNoInteractions(lifecycleService);
    }

    @Test
    void campaignInteraction_ShouldIgnoreMissingCampaignStatus() {
        // Arrange
        when(campaignService.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.empty());

        // Act
        eventBus.post(campaignInteraction());

        // Assert
        verifyNoInteractions(lifecycleService);
    }

    @Test
    void completedNonFinalQuest_ShouldNotCompleteCampaign() {
        // Arrange
        Campaign campaign = campaignWithFinalQuest(FINAL_QUEST);
        when(campaignRepository.findCampaignIdForQuest(REGULAR_QUEST))
                .thenReturn(Optional.of(CAMPAIGN_ID));
        when(campaignRepository.findById(CAMPAIGN_ID)).thenReturn(Optional.of(campaign));

        // Act
        eventBus.post(completedQuest(REGULAR_QUEST));

        // Assert
        verifyNoInteractions(lifecycleService);
    }

    @Test
    void completedStandaloneQuest_ShouldNotCompleteCampaign() {
        // Arrange
        when(campaignRepository.findCampaignIdForQuest(STANDALONE_QUEST))
                .thenReturn(Optional.empty());

        // Act
        eventBus.post(completedQuest(STANDALONE_QUEST));

        // Assert
        verifyNoInteractions(lifecycleService);
        verify(campaignRepository, never()).findById(anyString());
    }

    @Test
    void completedQuest_ShouldNotCompleteCampaign_WhenDefinitionIsMissing() {
        // Arrange
        when(campaignRepository.findCampaignIdForQuest(FINAL_QUEST))
                .thenReturn(Optional.of(CAMPAIGN_ID));
        when(campaignRepository.findById(CAMPAIGN_ID)).thenReturn(Optional.empty());

        // Act
        eventBus.post(completedQuest(FINAL_QUEST));

        // Assert
        verifyNoInteractions(lifecycleService);
    }

    @Test
    void completedQuest_ShouldNotCompleteCampaign_WhenCompletionIsNotConfigured() {
        // Arrange
        Campaign campaign = new Campaign();
        campaign.setId(CAMPAIGN_ID);
        when(campaignRepository.findCampaignIdForQuest(FINAL_QUEST))
                .thenReturn(Optional.of(CAMPAIGN_ID));
        when(campaignRepository.findById(CAMPAIGN_ID)).thenReturn(Optional.of(campaign));

        // Act
        eventBus.post(completedQuest(FINAL_QUEST));

        // Assert
        verifyNoInteractions(lifecycleService);
    }

    private Campaign campaignWithFinalQuest(String questName) {
        Completion completion = new Completion();
        completion.setFinalQuest(questName);
        Campaign campaign = new Campaign();
        campaign.setId(CAMPAIGN_ID);
        campaign.setCompletion(completion);
        return campaign;
    }

    private QuestCompletedEvent completedQuest(String questName) {
        Quest quest = new Quest();
        quest.setId(questName);
        quest.setName(questName);
        return new QuestCompletedEvent(PLAYER_ID, quest);
    }

    private CampaignInteractionEvent campaignInteraction() {
        return new CampaignInteractionEvent(PLAYER_ID, CAMPAIGN_ID);
    }
}
