package io.github.kevinkowalczyk.adventara.campaign.integration;

import io.github.kevinkowalczyk.adventara.testsupport.CampaignLogs;

import io.github.kevinkowalczyk.adventara.testsupport.QuestStatusSetup;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignRequirement;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignType;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Completion;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Exercises the real SQLite DAOs, caches, lifecycle services and EventBus together.
 * Campaign and quest definitions are deterministic in-memory fixtures; loading YAML is covered by loader tests.
 */
class CampaignLifecycleIntegrationTest {

    private static final CampaignId START_CAMPAIGN_ID = CampaignId.of("starter_campaign");
    private static final CampaignId SECOND_CAMPAIGN_ID = CampaignId.of("second_campaign");
    private static final CampaignId FOLLOW_UP_CAMPAIGN_ID = CampaignId.of("follow_up_campaign");
    private static final QuestId START_QUEST = QuestId.of("Starter Quest");
    private static final QuestId SECOND_QUEST = QuestId.of("Second Quest");
    private static final QuestId FOLLOW_UP_QUEST = QuestId.of("Follow-up Quest");
    private static final QuestId STANDALONE_QUEST = QuestId.of("Standalone Quest");

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final CampaignTestFixture fixture = CampaignTestFixture.create(
            database,
            List.of(startCampaign(), secondCampaign(), followUpCampaign()),
            Set.of(STANDALONE_QUEST),
            List.of(
                    quest(START_QUEST.value()),
                    quest(SECOND_QUEST.value()),
                    quest(FOLLOW_UP_QUEST.value()),
                    quest(STANDALONE_QUEST.value())));

    private final UUID playerId = UUID.randomUUID();

    @Nested
    class ActivateCampaign {

        @Test
        void tracksTheNewestCampaignWithoutPausingThePreviousOne() {
            // Arrange
            fixture.initializePlayerData(playerId);

            // Act
            fixture.campaignLifecycle.interact(playerId, START_CAMPAIGN_ID);
            fixture.campaignLifecycle.interact(playerId, SECOND_CAMPAIGN_ID);

            // Assert
            assertThat(fixture.campaignState.getCampaignStatus(playerId, SECOND_CAMPAIGN_ID))
                    .as("second campaign should be in progress")
                    .contains(CampaignStatus.IN_PROGRESS);
            assertThat(fixture.campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                    .as("previous campaign should remain in progress")
                    .contains(CampaignStatus.IN_PROGRESS);
            assertThat(fixture.campaignState.getTrackedCampaignId(playerId))
                    .as("most recently activated campaign should be tracked")
                    .contains(SECOND_CAMPAIGN_ID);
        }

        @Test
        void unlocksOnlyItsQuestsAndPersistsOnSave() {
            // Arrange
            fixture.initializePlayerData(playerId);

            // Act
            fixture.campaignLifecycle.interact(playerId, START_CAMPAIGN_ID);

            // Assert
            assertThat(fixture.campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                    .as("activated campaign status in the cache")
                    .contains(CampaignStatus.IN_PROGRESS);
            assertThat(fixture.questStatuses.statusOf(playerId, START_QUEST))
                    .as("start quest of the activated campaign")
                    .contains(QuestStatus.UNLOCKED);
            assertThat(fixture.questStatuses.statusOf(playerId, FOLLOW_UP_QUEST))
                    .as("unrelated campaign's quest should remain untouched")
                    .contains(QuestStatus.LOCKED);

            // Act
            boolean saved = fixture.persistenceService().save(playerId).join();

            // Assert
            assertThat(saved)
                    .as("result of persisting activated campaign data")
                    .isTrue();
            assertThat(fixture.persistence.daos.campaigns.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                    .as("persisted status of the activated campaign")
                    .contains(CampaignStatus.IN_PROGRESS);
            assertThat(fixture.persistence.daos.questStatuses.getQuestStatus(playerId, START_QUEST))
                    .as("persisted status of the unlocked start quest")
                    .isEqualTo(QuestStatus.UNLOCKED);
        }
    }

    @Nested
    class SelectCampaign {

        @Test
        void tracksAnotherInProgressCampaignWithoutChangingStates() {
            // Arrange
            fixture.initializePlayerData(playerId);
            fixture.campaignLifecycle.interact(playerId, START_CAMPAIGN_ID);
            fixture.campaignLifecycle.interact(playerId, SECOND_CAMPAIGN_ID);
            QuestStatus startQuestStatusBeforeSelection = fixture.questStatuses.statusOf(playerId, START_QUEST)
                    .orElseThrow();
            QuestStatus secondQuestStatusBeforeSelection = fixture.questStatuses.statusOf(playerId, SECOND_QUEST)
                    .orElseThrow();

            // Act
            fixture.campaignLifecycle.interact(playerId, START_CAMPAIGN_ID);

            // Assert
            assertThat(fixture.campaignState.getTrackedCampaignId(playerId))
                    .as("selected in-progress campaign should be tracked")
                    .contains(START_CAMPAIGN_ID);
            assertThat(fixture.campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                    .as("newly tracked campaign should remain in progress")
                    .contains(CampaignStatus.IN_PROGRESS);
            assertThat(fixture.campaignState.getCampaignStatus(playerId, SECOND_CAMPAIGN_ID))
                    .as("previously tracked campaign should remain in progress")
                    .contains(CampaignStatus.IN_PROGRESS);
            assertThat(fixture.questStatuses.statusOf(playerId, START_QUEST))
                    .as("tracking selection should not change start quest status")
                    .contains(startQuestStatusBeforeSelection);
            assertThat(fixture.questStatuses.statusOf(playerId, SECOND_QUEST))
                    .as("tracking selection should not change second quest status")
                    .contains(secondQuestStatusBeforeSelection);
        }

        @Test
        void rejectsACampaignThatIsNotInProgress() {
            // Arrange
            fixture.initializePlayerData(playerId);
            fixture.campaignLifecycle.interact(playerId, START_CAMPAIGN_ID);

            // Act
            fixture.campaignLifecycle.interact(playerId, FOLLOW_UP_CAMPAIGN_ID);

            // Assert
            assertThat(fixture.campaignState.getTrackedCampaignId(playerId))
                    .as("invalid selection should preserve the currently tracked campaign")
                    .contains(START_CAMPAIGN_ID);
            assertThat(fixture.campaignState.getCampaignStatus(playerId, FOLLOW_UP_CAMPAIGN_ID))
                    .as("follow up campaign should stay locked")
                    .contains(CampaignStatus.LOCKED);
            assertThat(fixture.campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                    .as("start campaign should still be in progress")
                    .contains(CampaignStatus.IN_PROGRESS);
        }
    }

    @Nested
    class TrackedCampaign {

        @Test
        void survivesSaveUnloadAndReload() {
            // Arrange
            fixture.initializePlayerData(playerId);
            fixture.campaignLifecycle.interact(playerId, START_CAMPAIGN_ID);

            // Act
            fixture.persistenceService().saveAndRemove(playerId).join();
            fixture.load(playerId);

            // Assert
            assertThat(fixture.campaignState.getTrackedCampaignId(playerId))
                    .as("tracked campaign after reloading player data")
                    .contains(START_CAMPAIGN_ID);
            assertThat(fixture.campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                    .as("campaign status after reloading player data")
                    .contains(CampaignStatus.IN_PROGRESS);
        }
    }

    @Nested
    class InitializePlayerData {

        @Test
        void unlocksOnlyTheRootCampaignAndTheStandaloneQuest() {
            // Act
            fixture.initializePlayerData(playerId);

            // Assert
            assertThat(fixture.campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                    .as("root campaign should be unlocked on init")
                    .contains(CampaignStatus.AVAILABLE);
            assertThat(fixture.campaignState.getCampaignStatus(playerId, FOLLOW_UP_CAMPAIGN_ID))
                    .as("dependent campaign should stay locked until its requirement is met")
                    .contains(CampaignStatus.LOCKED);
            assertThat(fixture.questStatuses.statusOf(playerId, STANDALONE_QUEST))
                    .as("standalone quest has no campaign gate, so it unlocks immediately")
                    .contains(QuestStatus.UNLOCKED);
            assertThat(fixture.questStatuses.statusOf(playerId, START_QUEST))
                    .as("campaign quest stays locked until its campaign is activated")
                    .contains(QuestStatus.LOCKED);
            assertThat(fixture.questStatuses.statusOf(playerId, FOLLOW_UP_QUEST))
                    .as("quest of a locked campaign should stay locked")
                    .contains(QuestStatus.LOCKED);

            // Assert — DAO layer (persisted state) has not been touched yet,
            // since nothing has been explicitly saved in this test
            assertThat(fixture.persistence.daos.campaigns.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                    .as("persisted status should still be the pre-unlock default")
                    .contains(CampaignStatus.LOCKED);
            assertThat(fixture.persistence.daos.campaigns.getCampaignStatus(playerId, FOLLOW_UP_CAMPAIGN_ID))
                    .as("persisted status for dependent campaign before saving")
                    .contains(CampaignStatus.LOCKED);
        }
    }

    @Nested
    class CompleteQuest {

        @Test
        void completingTheFinalQuestCompletesTheCampaignAndUnlocksTheDependentCampaign() {
            // Arrange
            fixture.initializePlayerData(playerId);
            progressQuestToReady(START_CAMPAIGN_ID, START_QUEST.value());

            // Act
            fixture.questLifecycle.interact(playerId, START_QUEST);

            // Assert
            assertThat(fixture.questStatuses.statusOf(playerId, START_QUEST))
                    .as("completed final quest status")
                    .contains(QuestStatus.COMPLETED);
            assertThat(fixture.campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                    .as("campaign should complete once its final quest is completed")
                    .contains(CampaignStatus.COMPLETED);
            assertThat(fixture.campaignState.getCampaignStatus(playerId, FOLLOW_UP_CAMPAIGN_ID))
                    .as("dependent campaign should become available once its requirement is met")
                    .contains(CampaignStatus.AVAILABLE);
        }

        @Test
        void rejectsAQuestFromACampaignThatIsNotInProgress() {
            // Arrange
            fixture.initializePlayerData(playerId);
            QuestStatusSetup.put(fixture.persistence.questLogCache, playerId, START_QUEST, QuestStatus.READY);

            // Act
            fixture.questLifecycle.interact(playerId, START_QUEST);

            // Assert
            assertThat(fixture.questStatuses.statusOf(playerId, START_QUEST))
                    .as("quest should not complete while its campaign is not in progress")
                    .contains(QuestStatus.READY);
            assertThat(fixture.campaignState.getCampaignStatus(playerId, START_CAMPAIGN_ID))
                    .as("campaign status after rejected quest completion")
                    .contains(CampaignStatus.AVAILABLE);
        }
    }

    @Nested
    class GlobalUnlock {

        @Test
        void considersOnlyStandaloneAndInProgressCampaignQuests() {
            // Arrange
            fixture.initializePlayerData(playerId);
            CampaignLogs.seed(fixture.persistence.campaignCache, playerId, START_CAMPAIGN_ID, CampaignStatus.IN_PROGRESS);

            // Act
            fixture.questLifecycle.unlockEligible(playerId);

            // Assert
            assertThat(fixture.questStatuses.statusOf(playerId, STANDALONE_QUEST))
                    .as("standalone quest after global unlock")
                    .contains(QuestStatus.UNLOCKED);
            assertThat(fixture.questStatuses.statusOf(playerId, START_QUEST))
                    .as("quest of the in-progress campaign should unlock")
                    .contains(QuestStatus.UNLOCKED);
            assertThat(fixture.questStatuses.statusOf(playerId, FOLLOW_UP_QUEST))
                    .as("quest of a campaign that is not in progress should stay locked")
                    .contains(QuestStatus.LOCKED);
        }
    }

    /**
     * Activates the given campaign, then activates and readies the given quest,
     * so a test can jump straight to exercising quest completion.
     */
    private void progressQuestToReady(CampaignId campaignId, String questName) {
        fixture.campaignLifecycle.interact(playerId, campaignId);
        fixture.questLifecycle.interact(playerId, QuestId.of(questName));
        QuestStatusSetup.put(fixture.persistence.questLogCache, playerId, QuestId.of(questName), QuestStatus.READY);
    }

    /**
     * Fixture data: one campaign chain (starter campaign, then a follow-up campaign gated by
     * CAMPAIGN_COMPLETED) plus one standalone quest with no campaign, so tests can exercise both
     * campaign-gated and ungated unlock paths.
     */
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
