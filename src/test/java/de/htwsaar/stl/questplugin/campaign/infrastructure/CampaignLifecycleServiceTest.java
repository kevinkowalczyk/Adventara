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

    private static final UUID PLAYER = UUID.fromString("2141f61f-fbc9-4a80-b895-377f27402540");
    private static final String CAMPAIGN_ID = "school_playtest";
    private static final String OTHER_CAMPAIGN_ID = "main_story";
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
        List<String> campaignQuests = List.of(START_QUEST, FINAL_QUEST);
        when(campaignService.getCampaignStatus(PLAYER, CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.AVAILABLE));
        when(campaignRepository.getQuestNames(CAMPAIGN_ID)).thenReturn(campaignQuests);

        lifecycleService.activateCampaign(PLAYER, CAMPAIGN_ID);

        verify(campaignService).updateStatus(
                PLAYER,
                CAMPAIGN_ID,
                CampaignStatus.IN_PROGRESS
        );
        verify(questLifecycleService).unlockQuests(PLAYER, campaignQuests);
        CampaignActivatedEvent event = capturePostedEvent(CampaignActivatedEvent.class);
        assertThat(event.getPlayer()).isEqualTo(PLAYER);
        assertThat(event.getCampaignId()).isEqualTo(CAMPAIGN_ID);
    }

    @ParameterizedTest
    @EnumSource(value = CampaignStatus.class, names = "AVAILABLE", mode = EnumSource.Mode.EXCLUDE)
    void activateCampaign_ShouldNotChangeCampaign_WhenStatusIsNotAvailable(CampaignStatus status) {
        when(campaignService.getCampaignStatus(PLAYER, CAMPAIGN_ID))
                .thenReturn(Optional.of(status));

        lifecycleService.activateCampaign(PLAYER, CAMPAIGN_ID);

        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(campaignRepository, questLifecycleService, eventBus);
    }

    @Test
    void activateCampaign_ShouldDoNothing_WhenCampaignStatusIsMissing() {
        when(campaignService.getCampaignStatus(PLAYER, CAMPAIGN_ID))
                .thenReturn(Optional.empty());

        lifecycleService.activateCampaign(PLAYER, CAMPAIGN_ID);

        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(campaignRepository, questLifecycleService, eventBus);
    }

    @Test
    void activateCampaign_ShouldLeaveAlreadyRunningCampaignUnchanged() {
        Campaign runningCampaign = campaign(OTHER_CAMPAIGN_ID, List.of());
        when(campaignService.getCampaignStatus(PLAYER, CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.AVAILABLE));
        when(campaignRepository.getQuestNames(CAMPAIGN_ID)).thenReturn(List.of(START_QUEST));

        lifecycleService.activateCampaign(PLAYER, CAMPAIGN_ID);

        verify(campaignService).updateStatus(PLAYER, CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);
        verify(campaignService, never()).updateStatus(
                eq(PLAYER),
                eq(runningCampaign.getId()),
                any()
        );
    }

    @Test
    void completeCampaign_ShouldCompleteInProgressCampaignAndUnlockEligibleCampaigns() {
        Campaign nextCampaign = campaign(OTHER_CAMPAIGN_ID, List.of());
        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
        requirement.setCampaign(CAMPAIGN_ID);
        nextCampaign.setRequirements(List.of(requirement));
        when(campaignService.getCampaignStatus(PLAYER, CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.IN_PROGRESS));
        when(campaignService.getCampaignsWithStatus(PLAYER, CampaignStatus.LOCKED))
                .thenReturn(List.of(nextCampaign));
        when(campaignService.getCampaignStatus(PLAYER, CAMPAIGN_ID))
                .thenReturn(
                        Optional.of(CampaignStatus.IN_PROGRESS),
                        Optional.of(CampaignStatus.COMPLETED)
                );

        lifecycleService.completeCampaign(PLAYER, CAMPAIGN_ID);

        verify(campaignService).updateStatus(PLAYER, CAMPAIGN_ID, CampaignStatus.COMPLETED);
        verify(campaignService).updateStatus(PLAYER, OTHER_CAMPAIGN_ID, CampaignStatus.AVAILABLE);
        assertThat(postedEvents())
                .anyMatch(CampaignCompletedEvent.class::isInstance)
                .anyMatch(CampaignAvailableEvent.class::isInstance);
    }

    @ParameterizedTest
    @EnumSource(value = CampaignStatus.class, names = "IN_PROGRESS", mode = EnumSource.Mode.EXCLUDE)
    void completeCampaign_ShouldDoNothing_WhenCampaignIsNotInProgress(CampaignStatus status) {
        when(campaignService.getCampaignStatus(PLAYER, CAMPAIGN_ID))
                .thenReturn(Optional.of(status));

        lifecycleService.completeCampaign(PLAYER, CAMPAIGN_ID);

        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(eventBus);
    }

    @Test
    void unlockEligibleCampaigns_ShouldKeepCampaignLocked_WhenRequirementIsNotMet() {
        Campaign lockedCampaign = campaign(CAMPAIGN_ID, List.of());
        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
        requirement.setCampaign(OTHER_CAMPAIGN_ID);
        lockedCampaign.setRequirements(List.of(requirement));
        when(campaignService.getCampaignsWithStatus(PLAYER, CampaignStatus.LOCKED))
                .thenReturn(List.of(lockedCampaign));
        when(campaignService.getCampaignStatus(PLAYER, OTHER_CAMPAIGN_ID))
                .thenReturn(Optional.of(CampaignStatus.IN_PROGRESS));

        lifecycleService.unlockEligibleCampaigns(PLAYER);

        verify(campaignService, never()).updateStatus(any(), any(), any());
        verifyNoInteractions(eventBus);
    }

    private Campaign campaign(String id, List<String> quests) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        campaign.setQuests(quests);
        return campaign;
    }

    private <T> T capturePostedEvent(Class<T> eventType) {
        return postedEvents().stream()
                .filter(eventType::isInstance)
                .map(eventType::cast)
                .findFirst()
                .orElseThrow();
    }

    private List<Object> postedEvents() {
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(eventBus, atLeastOnce()).post(captor.capture());
        return captor.getAllValues();
    }
}
