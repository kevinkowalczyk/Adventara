package de.htwsaar.stl.questplugin.campaign.infrastructure;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignRepository;
import de.htwsaar.stl.questplugin.campaign.domain.CampaignStatus;
import de.htwsaar.stl.questplugin.campaign.domain.model.Campaign;
import de.htwsaar.stl.questplugin.campaign.domain.model.CampaignRequirement;
import de.htwsaar.stl.questplugin.campaign.domain.model.CampaignType;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignActivatedEvent;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignAvailableEvent;
import de.htwsaar.stl.questplugin.campaign.infrastructure.events.CampaignCompletedEvent;
import de.htwsaar.stl.questplugin.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.questplugin.lifecycle.QuestLifecycleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class CampaignLifecycleServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("2141f61f-fbc9-4a80-b895-377f27402540");
    private static final String CAMPAIGN_ID = "school_playtest";
    private static final String OTHER_CAMPAIGN_ID = "main_story";
    private static final String THIRD_CAMPAIGN_ID = "side_story";
    private static final String START_QUEST = "WelcomeToTheVillage";
    private static final String FINAL_QUEST = "VillageTrial";

    private CampaignService campaignService;
    private CampaignRepository campaignRepository;
    private QuestLifecycleService questLifecycleService;
    private EventBus eventBus;
    private CampaignLifecycleService lifecycleService;

    @BeforeEach
    void setUp() {
        campaignService = mock(CampaignService.class);
        campaignRepository = mock(CampaignRepository.class);
        questLifecycleService = mock(QuestLifecycleService.class);
        eventBus = mock(EventBus.class);
        lifecycleService = new CampaignLifecycleServiceImpl(
                campaignService,
                campaignRepository,
                questLifecycleService,
                eventBus
        );
    }

    @Test
    void activateCampaign_ShouldStartAvailableCampaignAndUnlockOnlyItsQuests() {
        // Arrange
        List<String> campaignQuests = List.of(START_QUEST, FINAL_QUEST);
        when(campaignService.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.AVAILABLE));
        when(campaignRepository.getQuestNames(CAMPAIGN_ID)).thenReturn(campaignQuests);

        ArgumentCaptor<CampaignActivatedEvent> eventCaptor =
                ArgumentCaptor.forClass(CampaignActivatedEvent.class);

        // Act
        lifecycleService.activateCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService).updateStatus(
                PLAYER_ID,
                CAMPAIGN_ID,
                CampaignStatus.IN_PROGRESS
        );
        verify(questLifecycleService).unlockQuests(PLAYER_ID, campaignQuests);

        verify(eventBus).post(eventCaptor.capture());

        CampaignActivatedEvent event = eventCaptor.getValue();

        assertThat(event.getPlayer())
                .as("activated campaign event player")
                .isEqualTo(PLAYER_ID);
        assertThat(event.getCampaignId())
                .as("activated campaign event campaign ID")
                .isEqualTo(CAMPAIGN_ID);
    }

    @Test
    void selectCampaign_ShouldStartAvailableCampaign_WhenNoCampaignIsInProgress() {
        // Arrange
        List<String> campaignQuests = List.of(START_QUEST, FINAL_QUEST);
        givenCampaignIsAvailable(CAMPAIGN_ID);
        when(campaignService.getCampaignsWithStatus(PLAYER_ID, CampaignStatus.IN_PROGRESS))
                .thenReturn(List.of());
        when(campaignRepository.getQuestNames(CAMPAIGN_ID)).thenReturn(campaignQuests);

        // Act
        lifecycleService.selectCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService).updateStatus(
                PLAYER_ID,
                CAMPAIGN_ID,
                CampaignStatus.IN_PROGRESS
        );
        verify(questLifecycleService).unlockQuests(PLAYER_ID, campaignQuests);
        verify(eventBus).post(any(CampaignActivatedEvent.class));
    }

    @Test
    void selectCampaign_ShouldSwitchToAvailableCampaign_WhenOneCampaignIsInProgress() {
        // Arrange
        Campaign runningCampaign = campaign(OTHER_CAMPAIGN_ID, List.of());
        List<String> campaignQuests = List.of(START_QUEST, FINAL_QUEST);
        givenCampaignIsAvailable(CAMPAIGN_ID);
        when(campaignService.getCampaignsWithStatus(PLAYER_ID, CampaignStatus.IN_PROGRESS))
                .thenReturn(List.of(runningCampaign));
        when(campaignRepository.getQuestNames(CAMPAIGN_ID)).thenReturn(campaignQuests);

        // Act
        lifecycleService.selectCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService).updateStatus(
                PLAYER_ID,
                OTHER_CAMPAIGN_ID,
                CampaignStatus.AVAILABLE
        );
        verify(campaignService).updateStatus(
                PLAYER_ID,
                CAMPAIGN_ID,
                CampaignStatus.IN_PROGRESS
        );
        verify(questLifecycleService).unlockQuests(PLAYER_ID, campaignQuests);
        verify(eventBus).post(any(CampaignActivatedEvent.class));
    }

    @ParameterizedTest
    @EnumSource(value = CampaignStatus.class, names = "AVAILABLE", mode = EnumSource.Mode.EXCLUDE)
    void selectCampaign_ShouldDoNothing_WhenTargetCampaignIsNotAvailable(CampaignStatus status) {
        // Arrange
        when(campaignService.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(status));

        // Act
        lifecycleService.selectCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService, never()).getCampaignsWithStatus(
                PLAYER_ID,
                CampaignStatus.IN_PROGRESS
        );
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(campaignRepository, questLifecycleService, eventBus);
    }

    @Test
    void selectCampaign_ShouldDoNothing_WhenMultipleCampaignsAreInProgress() {
        // Arrange
        Campaign firstRunningCampaign = campaign(CAMPAIGN_ID, List.of());
        Campaign secondRunningCampaign = campaign(OTHER_CAMPAIGN_ID, List.of());
        givenCampaignIsAvailable(THIRD_CAMPAIGN_ID);
        when(campaignService.getCampaignsWithStatus(PLAYER_ID, CampaignStatus.IN_PROGRESS))
                .thenReturn(List.of(firstRunningCampaign, secondRunningCampaign));

        // Act
        lifecycleService.selectCampaign(PLAYER_ID, THIRD_CAMPAIGN_ID);

        // Assert
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(campaignRepository, questLifecycleService, eventBus);
    }

    @ParameterizedTest
    @EnumSource(value = CampaignStatus.class, names = "AVAILABLE", mode = EnumSource.Mode.EXCLUDE)
    void activateCampaign_ShouldNotChangeCampaign_WhenStatusIsNotAvailable(CampaignStatus status) {
        // Arrange
        when(campaignService.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(status));

        // Act
        lifecycleService.activateCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(campaignRepository, questLifecycleService, eventBus);
    }

    @Test
    void activateCampaign_ShouldDoNothing_WhenCampaignStatusIsMissing() {
        // Arrange
        when(campaignService.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.empty());

        // Act
        lifecycleService.activateCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(campaignRepository, questLifecycleService, eventBus);
    }

    @Test
    void activateCampaign_ShouldLeaveAlreadyRunningCampaignUnchanged() {
        // Arrange
        Campaign runningCampaign = campaign(OTHER_CAMPAIGN_ID, List.of());
        givenCampaignIsAvailable(CAMPAIGN_ID);
        when(campaignService.getCampaignsWithStatus(PLAYER_ID, CampaignStatus.IN_PROGRESS))
                .thenReturn(List.of(runningCampaign));

        // Act
        lifecycleService.activateCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(campaignRepository, questLifecycleService, eventBus);
    }

    @Test
    void completeCampaign_ShouldCompleteInProgressCampaignAndUnlockEligibleCampaigns() {
        // Arrange
        Campaign nextCampaign = campaign(OTHER_CAMPAIGN_ID, List.of());

        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
        requirement.setCampaign(CAMPAIGN_ID);
        nextCampaign.setRequirements(List.of(requirement));

        when(campaignService.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(
                        Optional.of(CampaignStatus.IN_PROGRESS),
                        Optional.of(CampaignStatus.COMPLETED)
                );

        when(campaignService.getCampaignsWithStatus(
                PLAYER_ID,
                CampaignStatus.LOCKED
        )).thenReturn(List.of(nextCampaign));

        ArgumentCaptor<CampaignCompletedEvent> completedEventCaptor =
                ArgumentCaptor.forClass(CampaignCompletedEvent.class);

        ArgumentCaptor<CampaignAvailableEvent> availableEventCaptor =
                ArgumentCaptor.forClass(CampaignAvailableEvent.class);

        // Act
        lifecycleService.completeCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService).updateStatus(
                PLAYER_ID,
                CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        );

        verify(campaignService).updateStatus(
                PLAYER_ID,
                OTHER_CAMPAIGN_ID,
                CampaignStatus.AVAILABLE
        );

        verify(eventBus).post(completedEventCaptor.capture());
        verify(eventBus).post(availableEventCaptor.capture());

        CampaignCompletedEvent completedEvent = completedEventCaptor.getValue();
        CampaignAvailableEvent availableEvent = availableEventCaptor.getValue();

        assertThat(completedEvent.getPlayer())
                .isEqualTo(PLAYER_ID);

        assertThat(completedEvent.getCampaignId())
                .isEqualTo(CAMPAIGN_ID);

        assertThat(availableEvent.getPlayer())
                .isEqualTo(PLAYER_ID);

        assertThat(availableEvent.getCampaignId())
                .isEqualTo(OTHER_CAMPAIGN_ID);
    }


    @ParameterizedTest
    @EnumSource(value = CampaignStatus.class, names = "IN_PROGRESS", mode = EnumSource.Mode.EXCLUDE)
    void completeCampaign_ShouldDoNothing_WhenCampaignIsNotInProgress(CampaignStatus status) {
        // Arrange
        when(campaignService.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(status));

        // Act
        lifecycleService.completeCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(eventBus);
    }

    @Test
    void unlockEligibleCampaigns_ShouldKeepCampaignLocked_WhenRequirementIsNotMet() {
        // Arrange
        Campaign lockedCampaign = campaign(CAMPAIGN_ID, List.of());
        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
        requirement.setCampaign(OTHER_CAMPAIGN_ID);
        lockedCampaign.setRequirements(List.of(requirement));
        when(campaignService.getCampaignsWithStatus(PLAYER_ID, CampaignStatus.LOCKED))
                .thenReturn(List.of(lockedCampaign));
        when(campaignService.getCampaignStatus(PLAYER_ID, OTHER_CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.IN_PROGRESS));

        // Act
        lifecycleService.unlockEligibleCampaigns(PLAYER_ID);

        // Assert
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(eventBus);
    }

    private Campaign campaign(String id, List<String> quests) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        campaign.setQuests(quests);
        return campaign;
    }

    private void givenCampaignIsAvailable(String campaignId) {
        when(campaignService.getCampaignStatus(PLAYER_ID, campaignId))
                .thenReturn(Optional.of(CampaignStatus.AVAILABLE));
    }
}
