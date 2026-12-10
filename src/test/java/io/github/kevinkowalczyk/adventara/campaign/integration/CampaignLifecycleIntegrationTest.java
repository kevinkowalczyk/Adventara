package io.github.kevinkowalczyk.adventara.campaign.integration;

import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignLifecycleService;
import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignRequirement;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignType;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Completion;
import io.github.kevinkowalczyk.adventara.campaign.infrastructure.database.CampaignDao;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.application.port.outbound.CampaignStateStore;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestLifecycleService;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusInitializer;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.QuestDefinitionSynchronizer;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.QuestStatusDao;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * Exercises the real SQLite DAOs, caches, lifecycle services and EventBus.
 * Campaign and quest definitions are deterministic in-memory fixtures;
 * loading YAML is covered independently by loader tests.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
        TestConfig.class,
        CampaignLifecycleIntegrationTest.FixtureConfig.class
})
class CampaignLifecycleIntegrationTest {

    private static final CampaignId START_CAMPAIGN_ID = CampaignId.of("starter_campaign");
    private static final CampaignId SECOND_CAMPAIGN_ID = CampaignId.of("second_campaign");
    private static final CampaignId FOLLOW_UP_CAMPAIGN_ID = CampaignId.of("follow_up_campaign");
    private static final QuestId START_QUEST = QuestId.of("Starter Quest");
    private static final QuestId SECOND_QUEST = QuestId.of("Second Quest");
    private static final QuestId FOLLOW_UP_QUEST = QuestId.of("Follow-up Quest");
    private static final QuestId STANDALONE_QUEST = QuestId.of("Standalone Quest");

    @Autowired
    private CampaignLifecycleService campaignLifecycleService;
    @Autowired
    private PlayerCampaignStateReader campaignState;
    @Autowired
    private CampaignStatusInitializer campaignStatusInitializer;
    @Autowired
    private CampaignStateStore campaignStateStore;
    @Autowired
    private QuestLifecycleService questLifecycleService;
    @Autowired
    private QuestStatusQuery questStatuses;
    @Autowired
    private QuestStatusStore questStatusStore;
    @Autowired
    private QuestStatusInitializer questStatusInitializer;
    @Autowired
    private CampaignRepository campaignRepository;
    @Autowired
    private QuestCatalogQuery questService;
    @Autowired
    private PlayerDataPersistenceService playerDataPersistenceService;

    @Autowired
    private PlayerLoadCoordinator playerLoads;
    @Autowired
    private CampaignDao campaignDao;
    @Autowired
    private QuestStatusDao questStatusDao;
    @Autowired
    private EventBus eventBus;
    @Autowired
    private QuestDefinitionSynchronizer questDefinitionSynchronizer;

    private UUID playerId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        questDefinitionSynchronizer.synchronize();
    }

    /**
     * Creates the player's cached campaign and quest state, then applies the
     * initial campaign and quest unlock rules without persisting the changes.
     */
    private void initializePlayerData() {
        // PlayerLogins.login(...) would run this sequence through the production login flow
        PlayerLogins.joinAndLoad(playerLoads, playerDataPersistenceService, playerId).join();
        questStatusInitializer.initializeMissing(playerId);
        campaignStatusInitializer.initializeMissing(playerId);

        campaignLifecycleService.unlockEligibleCampaigns(playerId);
        questLifecycleService.unlockEligible(playerId);
    }

    @Test
    void activateCampaign_ShouldTrackNewestCampaignWithoutPausingPreviousCampaign() {
        // Arrange
        initializePlayerData();

        // Act
        campaignLifecycleService.interact(playerId, START_CAMPAIGN_ID);
        campaignLifecycleService.interact(playerId, SECOND_CAMPAIGN_ID);

        // Assert
        assertThat(campaignState.getCampaignStatus(playerId, SECOND_CAMPAIGN_ID))
                .as("second campaign should be in progress")
                .contains(CampaignStatus.IN_PROGRESS);
        assertThat(campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                .as("previous campaign should remain in progress")
                .contains(CampaignStatus.IN_PROGRESS);
        assertThat(campaignState.getTrackedCampaignId(playerId))
                .as("most recently activated campaign should be tracked")
                .contains(SECOND_CAMPAIGN_ID);
    }

    @Test
    void selectCampaign_ShouldTrackAnotherInProgressCampaignWithoutChangingStates() {
        // Arrange
        initializePlayerData();
        campaignLifecycleService.interact(playerId, START_CAMPAIGN_ID);
        campaignLifecycleService.interact(playerId, SECOND_CAMPAIGN_ID);
        QuestStatus startQuestStatusBeforeSelection = questStatuses.statusOf(
                playerId,
                START_QUEST
        ).orElseThrow();
        QuestStatus secondQuestStatusBeforeSelection = questStatuses.statusOf(
                playerId,
                SECOND_QUEST
        ).orElseThrow();

        // Act
        campaignLifecycleService.interact(playerId, START_CAMPAIGN_ID);

        // Assert
        assertThat(campaignState.getTrackedCampaignId(playerId))
                .as("selected in-progress campaign should be tracked")
                .contains(START_CAMPAIGN_ID);
        assertThat(campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                .as("newly tracked campaign should remain in progress")
                .contains(CampaignStatus.IN_PROGRESS);
        assertThat(campaignState.getCampaignStatus(playerId, SECOND_CAMPAIGN_ID))
                .as("previously tracked campaign should remain in progress")
                .contains(CampaignStatus.IN_PROGRESS);
        assertThat(questStatuses.statusOf(playerId, START_QUEST))
                .as("tracking selection should not change start quest status")
                .contains(startQuestStatusBeforeSelection);
        assertThat(questStatuses.statusOf(playerId, SECOND_QUEST))
                .as("tracking selection should not change second quest status")
                .contains(secondQuestStatusBeforeSelection);
    }

    @Test
    void selectCampaign_ShouldRejectCampaignThatIsNotInProgress() {
        // Arrange
        initializePlayerData();
        campaignLifecycleService.interact(playerId, START_CAMPAIGN_ID);

        // Act
        campaignLifecycleService.interact(playerId, FOLLOW_UP_CAMPAIGN_ID);

        // Assert
        assertThat(campaignState.getTrackedCampaignId(playerId))
                .as("invalid selection should preserve the currently tracked campaign")
                .contains(START_CAMPAIGN_ID);
        assertThat(campaignState.getCampaignStatus(playerId, FOLLOW_UP_CAMPAIGN_ID))
                .as("follow up campaign should stay locked")
                .contains(CampaignStatus.LOCKED);

        assertThat(campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                .as("start campaign should still be in progress")
                .contains(CampaignStatus.IN_PROGRESS);
    }

    @Test
    void trackedCampaign_ShouldSurviveSaveUnloadAndReload() {
        // Arrange
        initializePlayerData();
        campaignLifecycleService.interact(playerId, START_CAMPAIGN_ID);

        // Act
        playerDataPersistenceService.saveAndRemove(playerId).join();
        PlayerLogins.joinAndLoad(playerLoads, playerDataPersistenceService, playerId).join();

        // Assert
        assertThat(campaignState.getTrackedCampaignId(playerId))
                .as("tracked campaign after reloading player data")
                .contains(START_CAMPAIGN_ID);
        assertThat(campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                .as("campaign status after reloading player data")
                .contains(CampaignStatus.IN_PROGRESS);
    }

    @Test
    void initializePlayerData_ShouldUnlockOnlyRootCampaignAndStandaloneQuest() {
        // Arrange

        // Act
        initializePlayerData();

        // Assert
        assertThat(campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                .as("root campaign should be unlocked on init")
                .contains(CampaignStatus.AVAILABLE);
        assertThat(campaignState.getCampaignStatus(playerId, FOLLOW_UP_CAMPAIGN_ID))
                .as("dependent campaign should stay locked until its requirement is met")
                .contains(CampaignStatus.LOCKED);
        assertThat(questStatuses.statusOf(playerId, STANDALONE_QUEST))
                .as("standalone quest has no campaign gate, so it unlocks immediately")
                .contains(QuestStatus.UNLOCKED);
        assertThat(questStatuses.statusOf(playerId, START_QUEST))
                .as("campaign quest stays locked until its campaign is activated")
                .contains(QuestStatus.LOCKED);
        assertThat(questStatuses.statusOf(playerId, FOLLOW_UP_QUEST))
                .as("quest of a locked campaign should stay locked")
                .contains(QuestStatus.LOCKED);

        // Assert — DAO layer (persisted state) has not been touched yet,
        // since nothing has been explicitly saved in this test
        assertThat(campaignDao.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                .as("persisted status should still be the pre-unlock default")
                .contains(CampaignStatus.LOCKED);
        assertThat(campaignDao.getCampaignStatus(playerId, FOLLOW_UP_CAMPAIGN_ID))
                .as("persisted status for dependent campaign before saving")
                .contains(CampaignStatus.LOCKED);
    }

    @Test
    void activateCampaign_ShouldUnlockOnlyItsQuestsAndPersistOnSave() {
        // Arrange
        initializePlayerData();

        // Act
        campaignLifecycleService.interact(playerId, START_CAMPAIGN_ID);

        // Assert
        assertThat(campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                .as("activated campaign status in the cache")
                .contains(CampaignStatus.IN_PROGRESS);
        assertThat(questStatuses.statusOf(playerId, START_QUEST))
                .as("start quest of the activated campaign")
                .contains(QuestStatus.UNLOCKED);
        assertThat(questStatuses.statusOf(playerId, FOLLOW_UP_QUEST))
                .as("unrelated campaign's quest should remain untouched")
                .contains(QuestStatus.LOCKED);

        // Act
        boolean saved = playerDataPersistenceService.save(playerId).join();

        // Assert
        assertThat(saved)
                .as("result of persisting activated campaign data")
                .isTrue();
        assertThat(campaignDao.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                .as("persisted status of the activated campaign")
                .contains(CampaignStatus.IN_PROGRESS);
        assertThat(questStatusDao.getQuestStatus(playerId, START_QUEST))
                .as("persisted status of the unlocked start quest")
                .isEqualTo(QuestStatus.UNLOCKED);
    }

    @Test
    void completeFinalQuest_ShouldCompleteCampaignAndMakeDependentCampaignAvailable() {
        // Arrange
        initializePlayerData();
        progressQuestToReady(START_CAMPAIGN_ID, START_QUEST.value());

        // Act
        questLifecycleService.interact(playerId, START_QUEST);

        // Assert
        assertThat(questStatuses.statusOf(playerId, START_QUEST))
                .as("completed final quest status")
                .contains(QuestStatus.COMPLETED);
        assertThat(campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                .as("campaign should complete once its final quest is completed")
                .contains(CampaignStatus.COMPLETED);
        assertThat(campaignState.getCampaignStatus(playerId, FOLLOW_UP_CAMPAIGN_ID))
                .as("dependent campaign should become available once its requirement is met")
                .contains(CampaignStatus.AVAILABLE);
    }

    @Test
    void completeQuest_ShouldRejectQuestFromCampaignThatIsNotInProgress() {
        // Arrange
        initializePlayerData();
        questStatusStore.put(playerId, START_QUEST, QuestStatus.READY);

        // Act
        questLifecycleService.interact(playerId, START_QUEST);

        // Assert
        assertThat(questStatuses.statusOf(playerId, START_QUEST))
                .as("quest should not complete while its campaign is not in progress")
                .contains(QuestStatus.READY);
        assertThat(campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                .as("campaign status after rejected quest completion")
                .contains(CampaignStatus.AVAILABLE);
    }

    @Test
    void globalUnlock_ShouldConsiderStandaloneAndInProgressCampaignQuestsOnly() {
        // Arrange
        initializePlayerData();
        campaignStateStore.put(playerId, START_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);

        // Act
        questLifecycleService.unlockEligible(playerId);

        // Assert
        assertThat(questStatuses.statusOf(playerId, STANDALONE_QUEST))
                .as("standalone quest after global unlock")
                .contains(QuestStatus.UNLOCKED);
        assertThat(questStatuses.statusOf(playerId, START_QUEST))
                .as("quest of the in-progress campaign should unlock")
                .contains(QuestStatus.UNLOCKED);
        assertThat(questStatuses.statusOf(playerId, FOLLOW_UP_QUEST))
                .as("quest of a campaign that is not in progress should stay locked")
                .contains(QuestStatus.LOCKED);
    }

    /**
     * Activates the given campaign, then activates and readies the given quest,
     * so a test can jump straight to exercising quest completion.
     */
    private void progressQuestToReady(CampaignId campaignId, String questName) {
        campaignLifecycleService.interact(playerId, campaignId);
        questLifecycleService.interact(playerId, QuestId.of(questName));
        questLifecycleService.markReady(playerId, QuestId.of(questName));
    }

    /**
     * Test fixture: one campaign chain (starter campaign -> follow-up campaign,
     * gated by CAMPAIGN_COMPLETED) plus one standalone quest with no campaign,
     * so tests can exercise both campaign-gated and ungated unlock paths.
     */
    static class FixtureConfig {

        @Bean
        @Primary
        CampaignRepository campaignRepository() {
            return new InMemoryCampaignRepository(
                    List.of(startCampaign(), secondCampaign(), followUpCampaign()),
                    Set.of(STANDALONE_QUEST)
            );
        }

        @Bean
        @Primary
        QuestDefinitionSource questDefinitions() {
            return new InMemoryQuestDefinitions(List.of(
                    quest(START_QUEST.value()),
                    quest(SECOND_QUEST.value()),
                    quest(FOLLOW_UP_QUEST.value()),
                    quest(STANDALONE_QUEST.value())
            ));
        }

        private static Campaign startCampaign() {
            Completion completion = new Completion();
            completion.setFinalQuest(START_QUEST);

            Campaign campaign = new Campaign();
            campaign.setId(START_CAMPAIGN_ID);
            campaign.setName("Starter campaign");
            campaign.setQuests(List.of(START_QUEST));
            campaign.setCompletion(completion);
            return campaign;
        }

        private static Campaign secondCampaign() {
            Completion completion = new Completion();
            completion.setFinalQuest(SECOND_QUEST);

            Campaign campaign = new Campaign();
            campaign.setId(SECOND_CAMPAIGN_ID);
            campaign.setName("Second campaign");
            campaign.setQuests(List.of(SECOND_QUEST));
            campaign.setCompletion(completion);
            return campaign;
        }

        private static Campaign followUpCampaign() {
            CampaignRequirement requirement = new CampaignRequirement();
            requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
            requirement.setCampaign(START_CAMPAIGN_ID);

            Campaign campaign = new Campaign();
            campaign.setId(FOLLOW_UP_CAMPAIGN_ID);
            campaign.setName("Follow-up campaign");
            campaign.setRequirements(List.of(requirement));
            campaign.setQuests(List.of(FOLLOW_UP_QUEST));
            return campaign;
        }

        private static Quest quest(String name) {
            return Quest.builder()
                    .id(QuestId.of(name))
                    .name(name)
                    .method(Availability.DEFAULT)
                    .questType(QuestType.FARMING)
                    .requirements(List.of())
                    .objectives(List.of())
                    .build();
        }
    }
}
