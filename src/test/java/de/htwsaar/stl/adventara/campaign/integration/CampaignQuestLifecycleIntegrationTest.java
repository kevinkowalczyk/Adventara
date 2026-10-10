package de.htwsaar.stl.adventara.campaign.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.mock;

import de.htwsaar.stl.adventara.campaign.domain.CampaignRepository;
import de.htwsaar.stl.adventara.campaign.domain.CampaignStatus;
import de.htwsaar.stl.adventara.campaign.domain.model.Campaign;
import de.htwsaar.stl.adventara.campaign.domain.model.Completion;
import de.htwsaar.stl.adventara.campaign.infrastructure.CampaignLifecycleService;
import de.htwsaar.stl.adventara.campaign.infrastructure.CampaignLifecycleServiceImpl;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCache;
import de.htwsaar.stl.adventara.campaign.infrastructure.cache.CampaignCacheImpl;
import de.htwsaar.stl.adventara.campaign.infrastructure.database.CampaignDao;
import de.htwsaar.stl.adventara.campaign.infrastructure.listener.CampaignListener;
import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignService;
import de.htwsaar.stl.adventara.campaign.infrastructure.service.CampaignServiceImpl;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCacheImpl;
import de.htwsaar.stl.adventara.quest.domain.lifecycle.QuestLifecycleService;
import de.htwsaar.stl.adventara.quest.domain.model.Availability;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import de.htwsaar.stl.adventara.quest.infrastructure.lifecycle.QuestLifecycleServiceImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCacheImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.status.database.QuestStatusDao;
import de.htwsaar.stl.adventara.quest.infrastructure.status.service.QuestStatusServiceImpl;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import de.htwsaar.stl.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import java.util.*;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Integrates the real campaign service/cache, quest status service/cache,
 * both lifecycle services and their EventBus listener.
 */
class CampaignQuestLifecycleIntegrationTest {

    private static final UUID PLAYER_ID = UUID.fromString("502d2e0d-b8a6-42d1-917f-fcbe720d8724");
    private static final String ACTIVE_CAMPAIGN_ID = "active_campaign";
    private static final String INACTIVE_CAMPAIGN_ID = "inactive_campaign";
    private static final String COMPLETED_CAMPAIGN_ID = "completed_campaign";
    private static final String ACTIVE_CAMPAIGN_QUEST = "Active Campaign Quest";
    private static final String INACTIVE_CAMPAIGN_QUEST = "Inactive Campaign Quest";
    private static final String COMPLETED_CAMPAIGN_QUEST = "Completed Campaign Quest";
    private static final String STANDALONE_QUEST = "Standalone Quest";

    private CampaignRepository campaignRepository;
    private QuestService questService;
    private CampaignCache campaignCache;
    private QuestStatusCache questStatusCache;
    private CampaignService campaignService;
    private QuestStatusService questStatusService;
    private QuestLifecycleService questLifecycleService;
    private CampaignLifecycleService campaignLifecycleService;
    private CampaignListener campaignListener;
    private EventBus eventBus;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        PlayerDataCache playerDataCache = new PlayerDataCacheImpl();
        campaignRepository = mock(CampaignRepository.class);
        questService = mock(QuestService.class);
        campaignCache = new CampaignCacheImpl(playerDataCache);
        questStatusCache = new QuestStatusCacheImpl(playerDataCache);

        campaignService = new CampaignServiceImpl(
                mock(CampaignDao.class),
                campaignCache,
                campaignRepository
        );
        questStatusService = new QuestStatusServiceImpl(
                questService,
                mock(QuestStatusDao.class),
                questStatusCache,
                new GreenrobotDomainEventPublisher(eventBus)
        );

        SkillProgressionService skillService = mock(SkillProgressionService.class);
        when(skillService.getSkills(PLAYER_ID)).thenReturn(List.of());
        questLifecycleService = new QuestLifecycleServiceImpl(mock(DomainEventSubscriptions.class),
                skillService,
                questStatusService,
                mock(QuestProgressService.class),
                questService,
                campaignService,
                new GreenrobotDomainEventPublisher(eventBus)
        );
        campaignLifecycleService = new CampaignLifecycleServiceImpl(
                campaignService,
                campaignRepository,
                questLifecycleService,
                new GreenrobotDomainEventPublisher(eventBus)
        );
        campaignListener = new CampaignListener(mock(DomainEventSubscriptions.class),
                campaignLifecycleService,
                campaignService,
                campaignRepository
        );
        var subscriptions = new GreenrobotDomainEventSubscriptions(eventBus);
        subscriptions.register(campaignListener);
        subscriptions.register(questLifecycleService);
    }

    @AfterEach
    void tearDown() {
        eventBus.unregister(campaignListener);
        eventBus.unregister(questLifecycleService);
    }

    @Test
    void completeQuest_ShouldCompleteOnlyQuestFromInProgressCampaign() {
        // Arrange
        Campaign activeCampaign = campaign(
                ACTIVE_CAMPAIGN_ID,
                ACTIVE_CAMPAIGN_QUEST,
                ACTIVE_CAMPAIGN_QUEST
        );
        Campaign inactiveCampaign = campaign(
                INACTIVE_CAMPAIGN_ID,
                INACTIVE_CAMPAIGN_QUEST,
                INACTIVE_CAMPAIGN_QUEST
        );
        stubCampaigns(activeCampaign, inactiveCampaign);
        when(campaignRepository.getStandaloneQuestNames()).thenReturn(Set.of());
        when(questService.getQuest(ACTIVE_CAMPAIGN_QUEST))
                .thenReturn(quest(ACTIVE_CAMPAIGN_QUEST));
        campaignCache.putAll(PLAYER_ID, Map.of(
                ACTIVE_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS,
                INACTIVE_CAMPAIGN_ID, CampaignStatus.AVAILABLE
        ));
        questStatusCache.putAll(PLAYER_ID, Map.of(
                ACTIVE_CAMPAIGN_QUEST, QuestStatus.READY,
                INACTIVE_CAMPAIGN_QUEST, QuestStatus.READY
        ));

        // Act
        questLifecycleService.completeQuest(PLAYER_ID, INACTIVE_CAMPAIGN_QUEST);
        questLifecycleService.completeQuest(PLAYER_ID, ACTIVE_CAMPAIGN_QUEST);

        // Assert
        assertThat(questStatusService.getQuestStatus(PLAYER_ID, INACTIVE_CAMPAIGN_QUEST))
                .as("status of the ready quest in a campaign that is not in progress")
                .isEqualTo(QuestStatus.READY);
        assertThat(questStatusService.getQuestStatus(PLAYER_ID, ACTIVE_CAMPAIGN_QUEST))
                .as("status of the ready quest in the in-progress campaign")
                .isEqualTo(QuestStatus.COMPLETED);
        assertThat(campaignService.getCampaignStatus(PLAYER_ID, ACTIVE_CAMPAIGN_ID))
                .as("status of the campaign whose final quest was completed")
                .contains(CampaignStatus.COMPLETED);
        assertThat(campaignService.getCampaignStatus(PLAYER_ID, INACTIVE_CAMPAIGN_ID))
                .as("status of the campaign that was not in progress")
                .contains(CampaignStatus.AVAILABLE);
    }

    @ParameterizedTest
    @EnumSource(value = CampaignStatus.class, names = "IN_PROGRESS", mode = EnumSource.Mode.EXCLUDE)
    void completeQuest_ShouldRejectCampaignQuest_WhenCampaignIsNotInProgress(
            CampaignStatus campaignStatus
    ) {
        // Arrange
        Campaign campaign = campaign(
                INACTIVE_CAMPAIGN_ID,
                INACTIVE_CAMPAIGN_QUEST,
                INACTIVE_CAMPAIGN_QUEST
        );
        stubCampaigns(campaign);
        when(campaignRepository.getStandaloneQuestNames()).thenReturn(Set.of());
        campaignCache.putAll(PLAYER_ID, Map.of(INACTIVE_CAMPAIGN_ID, campaignStatus));
        questStatusCache.putAll(
                PLAYER_ID,
                Map.of(INACTIVE_CAMPAIGN_QUEST, QuestStatus.READY)
        );

        // Act
        questLifecycleService.completeQuest(PLAYER_ID, INACTIVE_CAMPAIGN_QUEST);

        // Assert
        assertThat(questStatusService.getQuestStatus(PLAYER_ID, INACTIVE_CAMPAIGN_QUEST))
                .as("quest status after attempted completion with campaign status %s", campaignStatus)
                .isEqualTo(QuestStatus.READY);
        assertThat(campaignService.getCampaignStatus(PLAYER_ID, INACTIVE_CAMPAIGN_ID))
                .as("campaign status after attempted quest completion")
                .contains(campaignStatus);
        verify(questService, never()).getQuest(INACTIVE_CAMPAIGN_QUEST);
    }

    @Test
    void completeQuest_ShouldAllowStandaloneQuest() {
        // Arrange
        when(campaignRepository.getStandaloneQuestNames()).thenReturn(Set.of(STANDALONE_QUEST));
        when(questService.getQuest(STANDALONE_QUEST)).thenReturn(quest(STANDALONE_QUEST));
        questStatusCache.putAll(PLAYER_ID, Map.of(STANDALONE_QUEST, QuestStatus.READY));

        // Act
        questLifecycleService.completeQuest(PLAYER_ID, STANDALONE_QUEST);

        // Assert
        assertThat(questStatusService.getQuestStatus(PLAYER_ID, STANDALONE_QUEST))
                .as("status of a completed standalone quest")
                .isEqualTo(QuestStatus.COMPLETED);
    }

    @Test
    void globalUnlock_ShouldConsiderOnlyStandaloneAndInProgressCampaignQuests() {
        // Arrange
        Campaign activeCampaign = campaign(ACTIVE_CAMPAIGN_ID, ACTIVE_CAMPAIGN_QUEST, null);
        Campaign inactiveCampaign = campaign(INACTIVE_CAMPAIGN_ID, INACTIVE_CAMPAIGN_QUEST, null);
        Campaign completedCampaign = campaign(
                COMPLETED_CAMPAIGN_ID,
                COMPLETED_CAMPAIGN_QUEST,
                null
        );
        stubCampaigns(activeCampaign, inactiveCampaign, completedCampaign);
        stubQuestDefinitions(ACTIVE_CAMPAIGN_QUEST, STANDALONE_QUEST);
        when(campaignRepository.getStandaloneQuestNames()).thenReturn(Set.of(STANDALONE_QUEST));
        when(questService.getRequirements(anyString())).thenReturn(List.of());
        campaignCache.putAll(PLAYER_ID, Map.of(
                ACTIVE_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS,
                INACTIVE_CAMPAIGN_ID, CampaignStatus.AVAILABLE,
                COMPLETED_CAMPAIGN_ID, CampaignStatus.COMPLETED
        ));
        questStatusCache.putAll(PLAYER_ID, Map.of(
                ACTIVE_CAMPAIGN_QUEST, QuestStatus.LOCKED,
                INACTIVE_CAMPAIGN_QUEST, QuestStatus.LOCKED,
                COMPLETED_CAMPAIGN_QUEST, QuestStatus.LOCKED,
                STANDALONE_QUEST, QuestStatus.LOCKED
        ));

        // Act
        questLifecycleService.unlockQuests(PLAYER_ID);

        // Assert
        assertThat(questStatusService.getQuestStatus(PLAYER_ID, ACTIVE_CAMPAIGN_QUEST))
                .as("quest in the in-progress campaign")
                .isEqualTo(QuestStatus.UNLOCKED);
        assertThat(questStatusService.getQuestStatus(PLAYER_ID, STANDALONE_QUEST))
                .as("standalone quest")
                .isEqualTo(QuestStatus.UNLOCKED);
        assertThat(questStatusService.getQuestStatus(PLAYER_ID, INACTIVE_CAMPAIGN_QUEST))
                .as("quest in an available campaign")
                .isEqualTo(QuestStatus.LOCKED);
        assertThat(questStatusService.getQuestStatus(PLAYER_ID, COMPLETED_CAMPAIGN_QUEST))
                .as("quest in a completed campaign")
                .isEqualTo(QuestStatus.LOCKED);
        verify(questService, never()).getRequirements(INACTIVE_CAMPAIGN_QUEST);
        verify(questService, never()).getRequirements(COMPLETED_CAMPAIGN_QUEST);
    }

    @Test
    void activateCampaign_ShouldUnlockOnlyQuestsFromStartedCampaign() {
        // Arrange
        Campaign selectedCampaign = campaign(ACTIVE_CAMPAIGN_ID, ACTIVE_CAMPAIGN_QUEST, null);
        Campaign otherCampaign = campaign(INACTIVE_CAMPAIGN_ID, INACTIVE_CAMPAIGN_QUEST, null);
        stubCampaigns(selectedCampaign, otherCampaign);
        stubQuestDefinitions(ACTIVE_CAMPAIGN_QUEST);
        when(questService.getRequirements(ACTIVE_CAMPAIGN_QUEST)).thenReturn(List.of());
        campaignCache.putAll(PLAYER_ID, Map.of(
                ACTIVE_CAMPAIGN_ID, CampaignStatus.AVAILABLE,
                INACTIVE_CAMPAIGN_ID, CampaignStatus.AVAILABLE
        ));
        questStatusCache.putAll(PLAYER_ID, Map.of(
                ACTIVE_CAMPAIGN_QUEST, QuestStatus.LOCKED,
                INACTIVE_CAMPAIGN_QUEST, QuestStatus.LOCKED
        ));

        // Act
        campaignLifecycleService.activateCampaign(PLAYER_ID, ACTIVE_CAMPAIGN_ID);

        // Assert
        assertThat(campaignService.getCampaignStatus(PLAYER_ID, ACTIVE_CAMPAIGN_ID))
                .as("status of the started campaign")
                .contains(CampaignStatus.IN_PROGRESS);
        assertThat(campaignService.getCampaignStatus(PLAYER_ID, INACTIVE_CAMPAIGN_ID))
                .as("status of the unrelated campaign")
                .contains(CampaignStatus.AVAILABLE);
        assertThat(questStatusService.getQuestStatus(PLAYER_ID, ACTIVE_CAMPAIGN_QUEST))
                .as("quest of the started campaign")
                .isEqualTo(QuestStatus.UNLOCKED);
        assertThat(questStatusService.getQuestStatus(PLAYER_ID, INACTIVE_CAMPAIGN_QUEST))
                .as("quest of the unrelated campaign")
                .isEqualTo(QuestStatus.LOCKED);
        verify(questService, never()).getRequirements(INACTIVE_CAMPAIGN_QUEST);
    }

    private void stubCampaigns(Campaign... campaigns) {
        for (Campaign campaign : campaigns) {
            when(campaignRepository.findById(campaign.getId()))
                    .thenReturn(Optional.of(campaign));
            when(campaignRepository.getQuestKeys(campaign.getId()))
                    .thenReturn(campaign.getQuests());
            for (String questName : campaign.getQuests()) {
                when(campaignRepository.findCampaignIdForQuest(questName))
                        .thenReturn(Optional.of(campaign.getId()));
            }
        }
    }

    /** Supplies real definitions for candidates the automatic unlock path is allowed to inspect. */
    private void stubQuestDefinitions(String... questKeys) {
        for (String questKey : questKeys) {
            doReturn(quest(questKey)).when(questService).getQuest(questKey);
        }
    }

    private Campaign campaign(String id, String questName, String finalQuest) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        campaign.setQuests(List.of(questName));
        if (finalQuest != null) {
            Completion completion = new Completion();
            completion.setFinalQuest(finalQuest);
            campaign.setCompletion(completion);
        }
        return campaign;
    }

    private Quest quest(String questName) {
        Quest quest = new Quest();
        quest.setId(questName);
        quest.setName(questName);
        quest.setMethod(Availability.DEFAULT);
        return quest;
    }
}
