package de.htwsaar.stl.adventara.campaign.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.domain.model.CampaignRequirement;
import de.htwsaar.stl.adventara.campaign.domain.model.CampaignType;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignActivatedEvent;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignAvailableEvent;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignCompletedEvent;
import de.htwsaar.stl.adventara.campaign.domain.events.CampaignTrackingChangedEvent;
import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestUnlockUseCase;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;

class CampaignLifecycleServiceTest {

    private static final UUID PLAYER_ID = UUID.fromString("2141f61f-fbc9-4a80-b895-377f27402540");
    private static final String CAMPAIGN_ID = "school_playtest";
    private static final String OTHER_CAMPAIGN_ID = "main_story";
    private static final String START_QUEST = "WelcomeToTheVillage";
    private static final String FINAL_QUEST = "VillageTrial";

    private CampaignService campaignService;
    private PlayerCampaignStateReader campaignState;
    private CampaignRepository campaignRepository;
    private QuestUnlockUseCase questLifecycleService;
    private DomainEventPublisher eventPublisher;
    private CampaignLifecycleService lifecycleService;

    @BeforeEach
    void setUp() {
        campaignService = mock(CampaignService.class);
        campaignState = mock(PlayerCampaignStateReader.class);
        campaignRepository = mock(CampaignRepository.class);
        questLifecycleService = mock(QuestUnlockUseCase.class);
        eventPublisher = mock(DomainEventPublisher.class);
        lifecycleService = new CampaignLifecycleServiceImpl(
                campaignService,
                campaignState,
                campaignRepository,
                questLifecycleService,
                eventPublisher
        );
    }

    @Test
    void activateCampaign_ShouldStartAvailableCampaignAndUnlockOnlyItsQuests() {
        // Arrange
        List<String> campaignQuests = List.of(START_QUEST, FINAL_QUEST);
        when(campaignState.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.AVAILABLE));
        when(campaignRepository.getQuestKeys(CAMPAIGN_ID)).thenReturn(campaignQuests);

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
        verify(campaignService).trackCampaign(PLAYER_ID, CAMPAIGN_ID);
        verify(questLifecycleService).unlockEligible(PLAYER_ID, campaignQuests);

        verify(eventPublisher).publish(eventCaptor.capture());

        CampaignActivatedEvent event = eventCaptor.getValue();

        assertThat(event.getPlayer())
                .as("activated campaign event player")
                .isEqualTo(PLAYER_ID);
        assertThat(event.getCampaignId())
                .as("activated campaign event campaign ID")
                .isEqualTo(CAMPAIGN_ID);
    }

    @Test
    void selectCampaign_ShouldTrackInProgressCampaignWithoutChangingStatuses() {
        // Arrange
        when(campaignState.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.IN_PROGRESS));
        when(campaignState.getTrackedCampaign(PLAYER_ID))
                .thenReturn(Optional.of(OTHER_CAMPAIGN_ID), Optional.of(CAMPAIGN_ID));
        ArgumentCaptor<CampaignTrackingChangedEvent> trackingEventCaptor =
                ArgumentCaptor.forClass(CampaignTrackingChangedEvent.class);

        // Act
        lifecycleService.selectCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService).trackCampaign(PLAYER_ID, CAMPAIGN_ID);
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(campaignRepository, questLifecycleService);
        verify(eventPublisher).publish(trackingEventCaptor.capture());
        assertThat(trackingEventCaptor.getValue().getPreviousCampaignId())
                .contains(OTHER_CAMPAIGN_ID);
        assertThat(trackingEventCaptor.getValue().getCampaignId()).isEqualTo(CAMPAIGN_ID);
    }

    @ParameterizedTest
    @EnumSource(value = CampaignStatus.class, names = "IN_PROGRESS", mode = EnumSource.Mode.EXCLUDE)
    void selectCampaign_ShouldDoNothing_WhenCampaignIsNotInProgress(CampaignStatus status) {
        // Arrange
        when(campaignState.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(status));

        // Act
        lifecycleService.selectCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService, never()).trackCampaign(any(), any());
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(campaignRepository, questLifecycleService, eventPublisher);
        verify(eventPublisher, never()).publish(any(CampaignTrackingChangedEvent.class));
    }

    @Test
    void selectCampaign_ShouldDoNothing_WhenCampaignStatusIsMissing() {
        // Arrange
        when(campaignState.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.empty());

        // Act
        lifecycleService.selectCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService, never()).trackCampaign(any(), any());
        verifyNoInteractions(campaignRepository, questLifecycleService, eventPublisher);
        verify(eventPublisher, never()).publish(any(CampaignTrackingChangedEvent.class));
    }

    @Test
    void selectCampaign_ShouldDoNothing_WhenCampaignIsAlreadyTracked() {
        // Arrange
        when(campaignState.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.IN_PROGRESS));
        when(campaignState.getTrackedCampaign(PLAYER_ID))
                .thenReturn(Optional.of(CAMPAIGN_ID));

        // Act
        lifecycleService.selectCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService, never()).trackCampaign(any(), any());
        verifyNoInteractions(campaignRepository, questLifecycleService, eventPublisher);
        verify(eventPublisher, never()).publish(any(CampaignTrackingChangedEvent.class));
    }

    @ParameterizedTest
    @EnumSource(value = CampaignStatus.class, names = "AVAILABLE", mode = EnumSource.Mode.EXCLUDE)
    void activateCampaign_ShouldNotChangeCampaign_WhenStatusIsNotAvailable(CampaignStatus status) {
        // Arrange
        when(campaignState.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(status));

        // Act
        lifecycleService.activateCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(campaignRepository, questLifecycleService, eventPublisher);
    }

    @Test
    void activateCampaign_ShouldDoNothing_WhenCampaignStatusIsMissing() {
        // Arrange
        when(campaignState.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.empty());

        // Act
        lifecycleService.activateCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(campaignRepository, questLifecycleService, eventPublisher);
    }

    @Test
    void activateCampaign_ShouldLeaveOtherInProgressCampaignUnchanged() {
        // Arrange
        Campaign runningCampaign = campaign(OTHER_CAMPAIGN_ID, List.of());
        givenCampaignIsAvailable(CAMPAIGN_ID);
        when(campaignRepository.getQuestKeys(CAMPAIGN_ID)).thenReturn(List.of(START_QUEST));

        // Act
        lifecycleService.activateCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService).updateStatus(PLAYER_ID, CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);
        verify(campaignService).trackCampaign(PLAYER_ID, CAMPAIGN_ID);
        verify(campaignService, never()).updateStatus(
                PLAYER_ID,
                runningCampaign.getId(),
                CampaignStatus.AVAILABLE
        );
    }

    @Test
    void completeCampaign_ShouldCompleteInProgressCampaignAndUnlockEligibleCampaigns() {
        // Arrange
        Campaign nextCampaign = campaign(OTHER_CAMPAIGN_ID, List.of());

        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
        requirement.setCampaign(CAMPAIGN_ID);
        nextCampaign.setRequirements(List.of(requirement));

        when(campaignState.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.IN_PROGRESS));
        when(campaignState.getCampaignStatuses(PLAYER_ID))
                .thenReturn(Map.of(CAMPAIGN_ID, CampaignStatus.COMPLETED));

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

        verify(eventPublisher).publish(completedEventCaptor.capture());
        verify(eventPublisher).publish(availableEventCaptor.capture());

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

    @Test
    void completeCampaign_ShouldClearTracking_WhenCompletedCampaignWasTracked() {
        // Arrange
        when(campaignState.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.IN_PROGRESS));
        when(campaignState.getTrackedCampaign(PLAYER_ID))
                .thenReturn(Optional.of(CAMPAIGN_ID));
        when(campaignService.getCampaignsWithStatus(PLAYER_ID, CampaignStatus.LOCKED))
                .thenReturn(List.of());

        // Act
        lifecycleService.completeCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService).clearTrackedCampaign(PLAYER_ID);
        verify(campaignService).updateStatus(
                PLAYER_ID,
                CAMPAIGN_ID,
                CampaignStatus.COMPLETED
        );
    }


    @ParameterizedTest
    @EnumSource(value = CampaignStatus.class, names = "IN_PROGRESS", mode = EnumSource.Mode.EXCLUDE)
    void completeCampaign_ShouldDoNothing_WhenCampaignIsNotInProgress(CampaignStatus status) {
        // Arrange
        when(campaignState.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(status));

        // Act
        lifecycleService.completeCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(eventPublisher);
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
        when(campaignState.getCampaignStatus(PLAYER_ID, OTHER_CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.IN_PROGRESS));

        // Act
        lifecycleService.unlockEligibleCampaigns(PLAYER_ID);

        // Assert
        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void unlockEligibleCampaigns_ShouldUnlockCampaignWithoutRequirements() {
        // Arrange
        Campaign campaignWithoutRequirements = campaign(CAMPAIGN_ID, List.of());
        when(campaignService.getCampaignsWithStatus(PLAYER_ID, CampaignStatus.LOCKED))
                .thenReturn(List.of(campaignWithoutRequirements));

        // Act
        lifecycleService.unlockEligibleCampaigns(PLAYER_ID);

        // Assert
        verify(campaignService).updateStatus(PLAYER_ID, CAMPAIGN_ID, CampaignStatus.AVAILABLE);
        ArgumentCaptor<CampaignAvailableEvent> eventCaptor =
                ArgumentCaptor.forClass(CampaignAvailableEvent.class);
        verify(eventPublisher).publish(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getCampaignId())
                .as("a campaign without requirements should become available")
                .isEqualTo(CAMPAIGN_ID);
        assertThat(eventCaptor.getValue().getPlayer())
                .as("the availability event should identify the affected player")
                .isEqualTo(PLAYER_ID);
    }

    @Test
    void activateCampaign_ShouldPublishActivationBeforeUnlockingCampaignQuests() {
        // Arrange
        givenCampaignIsAvailable(CAMPAIGN_ID);
        when(campaignRepository.getQuestKeys(CAMPAIGN_ID)).thenReturn(List.of(START_QUEST));

        // Act
        lifecycleService.activateCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        var order = inOrder(campaignService, eventPublisher, questLifecycleService);
        order.verify(campaignService).updateStatus(PLAYER_ID, CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);
        order.verify(campaignService).trackCampaign(PLAYER_ID, CAMPAIGN_ID);
        order.verify(eventPublisher).publish(isA(CampaignActivatedEvent.class));
        order.verify(questLifecycleService).unlockEligible(PLAYER_ID, List.of(START_QUEST));
    }

    @Test
    void completeCampaign_ShouldKeepTracking_WhenAnotherCampaignIsTracked() {
        // Arrange
        when(campaignState.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.IN_PROGRESS));
        when(campaignState.getTrackedCampaign(PLAYER_ID))
                .thenReturn(Optional.of(OTHER_CAMPAIGN_ID));
        when(campaignService.getCampaignsWithStatus(PLAYER_ID, CampaignStatus.LOCKED))
                .thenReturn(List.of());

        // Act
        lifecycleService.completeCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        verify(campaignService).updateStatus(PLAYER_ID, CAMPAIGN_ID, CampaignStatus.COMPLETED);
        verify(campaignService, never()).clearTrackedCampaign(any());
    }

    @Test
    void completeCampaign_ShouldPublishCompletionBeforeUnlockingDependentCampaigns() {
        // Arrange
        Campaign nextCampaign = campaign(OTHER_CAMPAIGN_ID, List.of());
        when(campaignState.getCampaignStatus(PLAYER_ID, CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.IN_PROGRESS));
        when(campaignService.getCampaignsWithStatus(PLAYER_ID, CampaignStatus.LOCKED))
                .thenReturn(List.of(nextCampaign));

        // Act
        lifecycleService.completeCampaign(PLAYER_ID, CAMPAIGN_ID);

        // Assert
        var order = inOrder(eventPublisher);
        order.verify(eventPublisher).publish(isA(CampaignCompletedEvent.class));
        order.verify(eventPublisher).publish(isA(CampaignAvailableEvent.class));
    }

    private Campaign campaign(String id, List<String> quests) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        campaign.setQuests(quests);
        return campaign;
    }

    private void givenCampaignIsAvailable(String campaignId) {
        when(campaignState.getCampaignStatus(PLAYER_ID, campaignId))
                .thenReturn(Optional.of(CampaignStatus.AVAILABLE));
    }
}
