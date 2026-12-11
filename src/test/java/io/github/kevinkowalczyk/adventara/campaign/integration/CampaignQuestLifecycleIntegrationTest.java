package io.github.kevinkowalczyk.adventara.campaign.integration;

import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.PlayerCampaignStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Completion;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignLifecycleService;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.cache.CampaignCache;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.listener.CampaignListener;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignStateQueryService;
import io.github.kevinkowalczyk.adventara.campaign.application.service.PlayerQuestScopeService;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestLifecycleService;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestProgressService;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusQueryService;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestStatusWriter;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.adapter.CampaignQuestPlayabilityAdapter;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.listener.QuestLifecycleEventListener;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.adapter.GreenrobotDomainEventSubscriptions;
import java.util.*;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Integrates the real campaign service/cache, quest status service/cache,
 * both lifecycle services and their EventBus listener.
 */
class CampaignQuestLifecycleIntegrationTest {

    private static final UUID PLAYER_ID = UUID.fromString("502d2e0d-b8a6-42d1-917f-fcbe720d8724");
    private static final CampaignId ACTIVE_CAMPAIGN_ID = CampaignId.of("active_campaign");
    private static final CampaignId INACTIVE_CAMPAIGN_ID = CampaignId.of("inactive_campaign");
    private static final CampaignId COMPLETED_CAMPAIGN_ID = CampaignId.of("completed_campaign");
    private static final QuestId ACTIVE_CAMPAIGN_QUEST = QuestId.of("Active Campaign Quest");
    private static final QuestId INACTIVE_CAMPAIGN_QUEST = QuestId.of("Inactive Campaign Quest");
    private static final QuestId COMPLETED_CAMPAIGN_QUEST = QuestId.of("Completed Campaign Quest");
    private static final QuestId STANDALONE_QUEST = QuestId.of("Standalone Quest");

    private CampaignRepository campaignRepository;
    private QuestCatalogQuery questService;
    private CampaignCache campaignCache;
    private QuestStatusCache questStatusCache;
    private PlayerCampaignStateReader campaignState;
    private QuestStatusQuery questStatuses;
    private QuestLifecycleService questLifecycleService;
    private QuestLifecycleEventListener questLifecycleEvents;
    private CampaignLifecycleService campaignLifecycleService;
    private CampaignListener campaignListener;
    private EventBus eventBus;

    @BeforeEach
    void setUp() {
        eventBus = new EventBus();
        PlayerDataCache playerDataCache = new PlayerDataCache();
        campaignRepository = mock(CampaignRepository.class);
        questService = mock(QuestCatalogQuery.class);
        campaignCache = new CampaignCache(playerDataCache);
        questStatusCache = new QuestStatusCache(playerDataCache);

        campaignState = new CampaignStateQueryService(campaignCache);
        questStatuses = new QuestStatusQueryService(questStatusCache);
        QuestStatusWriter questStatusWriter = new QuestStatusWriter(
                questStatusCache,
                new GreenrobotDomainEventPublisher(eventBus)
        );

        questLifecycleService = new QuestLifecycleService(
                questService,
                questStatusCache,
                questStatusWriter,
                mock(QuestProgressService.class),
                (player, completed, npcId) -> new RequirementContext(completed, List.of(), npcId),
                new CampaignQuestPlayabilityAdapter(new PlayerQuestScopeService(
                        questStatuses, campaignState, campaignRepository, questService)),
                new GreenrobotDomainEventPublisher(eventBus)
        );
        questLifecycleEvents = new QuestLifecycleEventListener(
                mock(DomainEventSubscriptions.class), questLifecycleService, questLifecycleService);
        campaignLifecycleService = new CampaignLifecycleService(
                campaignCache,
                campaignRepository,
                questLifecycleService,
                new GreenrobotDomainEventPublisher(eventBus)
        );
        campaignListener = new CampaignListener(mock(DomainEventSubscriptions.class),
                campaignLifecycleService, campaignLifecycleService);
        var subscriptions = new GreenrobotDomainEventSubscriptions(eventBus);
        subscriptions.register(campaignListener);
        subscriptions.register(questLifecycleEvents);
    }

    @AfterEach
    void tearDown() {
        eventBus.unregister(campaignListener);
        eventBus.unregister(questLifecycleEvents);
    }

    @Nested
    class CompleteQuest {

        @Test
        void completesOnlyTheQuestFromAnInProgressCampaign() {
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
            when(campaignRepository.getStandaloneQuestIds()).thenReturn(Set.of());
            when(questService.getQuest(ACTIVE_CAMPAIGN_QUEST))
                    .thenReturn(Optional.of(quest(ACTIVE_CAMPAIGN_QUEST)));
            campaignCache.putAll(new PlayerCampaignStatuses(PLAYER_ID, Map.of(
                    ACTIVE_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS,
                    INACTIVE_CAMPAIGN_ID, CampaignStatus.AVAILABLE
            )));
            putStatuses(PLAYER_ID, Map.of(
                    ACTIVE_CAMPAIGN_QUEST, QuestStatus.READY,
                    INACTIVE_CAMPAIGN_QUEST, QuestStatus.READY
            ));

            // Act
            questLifecycleService.interact(PLAYER_ID, INACTIVE_CAMPAIGN_QUEST);
            questLifecycleService.interact(PLAYER_ID, ACTIVE_CAMPAIGN_QUEST);

            // Assert
            assertThat(questStatuses.statusOf(PLAYER_ID, INACTIVE_CAMPAIGN_QUEST))
                    .as("status of the ready quest in a campaign that is not in progress")
                    .contains(QuestStatus.READY);
            assertThat(questStatuses.statusOf(PLAYER_ID, ACTIVE_CAMPAIGN_QUEST))
                    .as("status of the ready quest in the in-progress campaign")
                    .contains(QuestStatus.COMPLETED);
            assertThat(campaignState.getCampaignStatus(PLAYER_ID, ACTIVE_CAMPAIGN_ID))
                    .as("status of the campaign whose final quest was completed")
                    .contains(CampaignStatus.COMPLETED);
            assertThat(campaignState.getCampaignStatus(PLAYER_ID, INACTIVE_CAMPAIGN_ID))
                    .as("status of the campaign that was not in progress")
                    .contains(CampaignStatus.AVAILABLE);
        }

        @ParameterizedTest
        @EnumSource(value = CampaignStatus.class, names = "IN_PROGRESS", mode = EnumSource.Mode.EXCLUDE)
        void rejectsACampaignQuestWhenItsCampaignIsNotInProgress(
                CampaignStatus campaignStatus
        ) {
            // Arrange
            Campaign campaign = campaign(
                    INACTIVE_CAMPAIGN_ID,
                    INACTIVE_CAMPAIGN_QUEST,
                    INACTIVE_CAMPAIGN_QUEST
            );
            stubCampaigns(campaign);
            when(campaignRepository.getStandaloneQuestIds()).thenReturn(Set.of());
            campaignCache.putAll(new PlayerCampaignStatuses(PLAYER_ID, Map.of(INACTIVE_CAMPAIGN_ID, campaignStatus)));
            putStatuses(
                    PLAYER_ID,
                    Map.of(INACTIVE_CAMPAIGN_QUEST, QuestStatus.READY)
            );

            // Act
            questLifecycleService.interact(PLAYER_ID, INACTIVE_CAMPAIGN_QUEST);

            // Assert
            assertThat(questStatuses.statusOf(PLAYER_ID, INACTIVE_CAMPAIGN_QUEST))
                    .as("quest status after attempted completion with campaign status %s", campaignStatus)
                    .contains(QuestStatus.READY);
            assertThat(campaignState.getCampaignStatus(PLAYER_ID, INACTIVE_CAMPAIGN_ID))
                    .as("campaign status after attempted quest completion")
                    .contains(campaignStatus);
            verify(questService, never()).getQuest(INACTIVE_CAMPAIGN_QUEST);
        }

        @Test
        void allowsAStandaloneQuest() {
            // Arrange
            when(campaignRepository.getStandaloneQuestIds()).thenReturn(Set.of(STANDALONE_QUEST));
            when(questService.getQuest(STANDALONE_QUEST)).thenReturn(Optional.of(quest(STANDALONE_QUEST)));
            putStatuses(PLAYER_ID, Map.of(STANDALONE_QUEST, QuestStatus.READY));

            // Act
            questLifecycleService.interact(PLAYER_ID, STANDALONE_QUEST);

            // Assert
            assertThat(questStatuses.statusOf(PLAYER_ID, STANDALONE_QUEST))
                    .as("status of a completed standalone quest")
                    .contains(QuestStatus.COMPLETED);
        }
    }

    @Nested
    class GlobalUnlock {

        @Test
        void considersOnlyStandaloneAndInProgressCampaignQuests() {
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
            when(campaignRepository.getStandaloneQuestIds()).thenReturn(Set.of(STANDALONE_QUEST));
            campaignCache.putAll(new PlayerCampaignStatuses(PLAYER_ID, Map.of(
                    ACTIVE_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS,
                    INACTIVE_CAMPAIGN_ID, CampaignStatus.AVAILABLE,
                    COMPLETED_CAMPAIGN_ID, CampaignStatus.COMPLETED
            )));
            putStatuses(PLAYER_ID, Map.of(
                    ACTIVE_CAMPAIGN_QUEST, QuestStatus.LOCKED,
                    INACTIVE_CAMPAIGN_QUEST, QuestStatus.LOCKED,
                    COMPLETED_CAMPAIGN_QUEST, QuestStatus.LOCKED,
                    STANDALONE_QUEST, QuestStatus.LOCKED
            ));

            // Act
            questLifecycleService.unlockEligible(PLAYER_ID);

            // Assert
            assertThat(questStatuses.statusOf(PLAYER_ID, ACTIVE_CAMPAIGN_QUEST))
                    .as("quest in the in-progress campaign")
                    .contains(QuestStatus.UNLOCKED);
            assertThat(questStatuses.statusOf(PLAYER_ID, STANDALONE_QUEST))
                    .as("standalone quest")
                    .contains(QuestStatus.UNLOCKED);
            assertThat(questStatuses.statusOf(PLAYER_ID, INACTIVE_CAMPAIGN_QUEST))
                    .as("quest in an available campaign")
                    .contains(QuestStatus.LOCKED);
            assertThat(questStatuses.statusOf(PLAYER_ID, COMPLETED_CAMPAIGN_QUEST))
                    .as("quest in a completed campaign")
                    .contains(QuestStatus.LOCKED);
            verify(questService, never()).getQuest(INACTIVE_CAMPAIGN_QUEST);
            verify(questService, never()).getQuest(COMPLETED_CAMPAIGN_QUEST);
        }
    }

    @Nested
    class ActivateCampaign {

        @Test
        void unlocksOnlyQuestsFromTheStartedCampaign() {
            // Arrange
            Campaign selectedCampaign = campaign(ACTIVE_CAMPAIGN_ID, ACTIVE_CAMPAIGN_QUEST, null);
            Campaign otherCampaign = campaign(INACTIVE_CAMPAIGN_ID, INACTIVE_CAMPAIGN_QUEST, null);
            stubCampaigns(selectedCampaign, otherCampaign);
            stubQuestDefinitions(ACTIVE_CAMPAIGN_QUEST);
            campaignCache.putAll(new PlayerCampaignStatuses(PLAYER_ID, Map.of(
                    ACTIVE_CAMPAIGN_ID, CampaignStatus.AVAILABLE,
                    INACTIVE_CAMPAIGN_ID, CampaignStatus.AVAILABLE
            )));
            putStatuses(PLAYER_ID, Map.of(
                    ACTIVE_CAMPAIGN_QUEST, QuestStatus.LOCKED,
                    INACTIVE_CAMPAIGN_QUEST, QuestStatus.LOCKED
            ));

            // Act
            campaignLifecycleService.interact(PLAYER_ID, ACTIVE_CAMPAIGN_ID);

            // Assert
            assertThat(campaignState.getCampaignStatus(PLAYER_ID, ACTIVE_CAMPAIGN_ID))
                    .as("status of the started campaign")
                    .contains(CampaignStatus.IN_PROGRESS);
            assertThat(campaignState.getCampaignStatus(PLAYER_ID, INACTIVE_CAMPAIGN_ID))
                    .as("status of the unrelated campaign")
                    .contains(CampaignStatus.AVAILABLE);
            assertThat(questStatuses.statusOf(PLAYER_ID, ACTIVE_CAMPAIGN_QUEST))
                    .as("quest of the started campaign")
                    .contains(QuestStatus.UNLOCKED);
            assertThat(questStatuses.statusOf(PLAYER_ID, INACTIVE_CAMPAIGN_QUEST))
                    .as("quest of the unrelated campaign")
                    .contains(QuestStatus.LOCKED);
            verify(questService, never()).getQuest(INACTIVE_CAMPAIGN_QUEST);
        }
    }

    private void stubCampaigns(Campaign... campaigns) {
        for (Campaign campaign : campaigns) {
            when(campaignRepository.findById(campaign.getId()))
                    .thenReturn(Optional.of(campaign));
            when(campaignRepository.getQuestIds(campaign.getId()))
                    .thenReturn(campaign.getQuests());
            for (QuestId questName : campaign.getQuests()) {
                when(campaignRepository.findCampaignIdForQuest(questName))
                        .thenReturn(Optional.of(campaign.getId()));
            }
        }
    }

    /** Supplies real definitions for candidates the automatic unlock path is allowed to inspect. */
    private void stubQuestDefinitions(QuestId... questIds) {
        for (QuestId questId : questIds) {
            doReturn(Optional.of(quest(questId))).when(questService).getQuest(questId);
        }
    }

    private Campaign campaign(CampaignId id, QuestId questName, QuestId finalQuest) {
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

    private Quest quest(QuestId questId) {
        return Quest.builder()
                .id(questId)
                .name(questId.value())
                .method(Availability.DEFAULT)
                .build();
    }

    private void putStatuses(UUID player, Map<QuestId, QuestStatus> statuses) {
        questStatusCache.putAll(new PlayerQuestStatuses(player, statuses));
    }
}
