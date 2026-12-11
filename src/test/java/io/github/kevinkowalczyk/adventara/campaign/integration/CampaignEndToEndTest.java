package io.github.kevinkowalczyk.adventara.campaign.integration;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignAvailableEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignCompletedEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignRequirement;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignType;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Completion;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Exercises complete gameplay paths through the real EventBus, lifecycle services,
 * caches and database-backed player-data lifecycle. YAML parsing and Bukkit event
 * translation are intentionally outside this test boundary.
 */
class CampaignEndToEndTest {

    private static final CampaignId FOREST_CAMPAIGN_ID = CampaignId.of("forest_campaign");
    private static final CampaignId BUILDER_CAMPAIGN_ID = CampaignId.of("builder_campaign");
    private static final CampaignId FOLLOW_UP_CAMPAIGN_ID = CampaignId.of("village_campaign");
    private static final QuestId FOREST_QUEST = QuestId.of("Gather Timber");
    private static final QuestId BUILDER_QUEST = QuestId.of("Gather Building Timber");
    private static final QuestId FOLLOW_UP_QUEST = QuestId.of("Repair the Village");
    private static final QuestId STANDALONE_QUEST = QuestId.of("Mine Daily Stone");
    private static final String FOREST_OBJECTIVE = "Break one log";
    private static final String BUILDER_OBJECTIVE = "Collect one building log";
    private static final String FOLLOW_UP_OBJECTIVE = "Mine one stone block";
    private static final String STANDALONE_OBJECTIVE = "Mine daily stone";
    private static final int REQUIRED_BLOCKS = 1;

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    /**
     * Two independent campaigns sharing a WOOD objective, a campaign unlocked by completing the forest
     * campaign, and one unrelated standalone quest. This topology exposes tracking, parallel progress
     * and campaign-unlock behavior.
     */
    private final CampaignTestFixture fixture = CampaignTestFixture.create(
            database,
            List.of(forestCampaign(), builderCampaign(), followUpCampaign()),
            Set.of(STANDALONE_QUEST),
            List.of(
                    quest(FOREST_QUEST, FOREST_OBJECTIVE, BlockKey.minecraft("oak_log")),
                    quest(BUILDER_QUEST, BUILDER_OBJECTIVE, BlockKey.minecraft("oak_log")),
                    quest(FOLLOW_UP_QUEST, FOLLOW_UP_OBJECTIVE, BlockKey.minecraft("stone")),
                    quest(STANDALONE_QUEST, STANDALONE_OBJECTIVE, BlockKey.minecraft("stone"))));

    private final UUID playerId = UUID.randomUUID();
    private final CampaignEventRecorder eventRecorder = new CampaignEventRecorder();

    @BeforeEach
    void recordDomainEvents() {
        fixture.eventBus.register(eventRecorder);
    }

    @Nested
    class UntrackedCampaignQuest {

        @Test
        void progressesAndCompletesThroughEvents() {
            // Arrange
            fixture.initializePlayerData(playerId);
            activateCampaignQuest(FOREST_CAMPAIGN_ID, FOREST_QUEST);
            fixture.campaignLifecycle.interact(playerId, BUILDER_CAMPAIGN_ID);
            eventRecorder.clear();

            // Act
            postBlockBroken(BlockKey.minecraft("oak_log"));

            // Assert
            assertThat(fixture.questStatuses.statusOf(playerId, FOREST_QUEST))
                    .as("active quest of an untracked in-progress campaign should become ready")
                    .contains(QuestStatus.READY);
            assertThat(fixture.campaignState.getTrackedCampaignId(playerId))
                    .as("progress in another campaign should not change the tracked campaign")
                    .contains(BUILDER_CAMPAIGN_ID);
            assertThat(eventRecorder.progressUpdatedEvents)
                    .as("progress update emitted for the matching active quest")
                    .extracting(ProgressUpdatedEvent::getQuestId)
                    .containsExactly(FOREST_QUEST);
            assertThat(eventRecorder.questReadyEvents)
                    .as("ready event emitted after completing the quest objective")
                    .extracting(QuestReadyEvent::getQuestId)
                    .containsExactly(FOREST_QUEST);

            // Act
            fixture.eventBus.post(new QuestInteractionEvent(playerId, FOREST_QUEST));

            // Assert
            assertThat(fixture.questStatuses.statusOf(playerId, FOREST_QUEST))
                    .as("ready quest should complete through the interaction event")
                    .contains(QuestStatus.COMPLETED);
            assertThat(fixture.campaignState.getCampaignStatus(playerId, FOREST_CAMPAIGN_ID))
                    .as("campaign should complete when its final quest completes")
                    .contains(CampaignStatus.COMPLETED);
            assertThat(fixture.campaignState.getCampaignStatus(playerId, FOLLOW_UP_CAMPAIGN_ID))
                    .as("dependent campaign should become available")
                    .contains(CampaignStatus.AVAILABLE);
            assertThat(fixture.campaignState.getCampaignStatus(playerId, BUILDER_CAMPAIGN_ID))
                    .as("unrelated in-progress campaign should remain unchanged")
                    .contains(CampaignStatus.IN_PROGRESS);
            assertThat(fixture.campaignState.getTrackedCampaignId(playerId))
                    .as("completing an untracked campaign should preserve tracking")
                    .contains(BUILDER_CAMPAIGN_ID);
            assertThat(eventRecorder.questCompletedEvents)
                    .as("quest completion event emitted for the final quest")
                    .extracting(QuestCompletedEvent::getQuestId)
                    .containsExactly(FOREST_QUEST);
            assertThat(eventRecorder.campaignCompletedEvents)
                    .as("campaign completion event emitted for the finished campaign")
                    .extracting(CampaignCompletedEvent::getCampaignId)
                    .containsExactly(FOREST_CAMPAIGN_ID);
            assertThat(eventRecorder.campaignAvailableEvents)
                    .as("availability event emitted for the newly unlocked campaign")
                    .extracting(CampaignAvailableEvent::getCampaignId)
                    .containsExactly(FOLLOW_UP_CAMPAIGN_ID);
        }
    }

    @Nested
    class BlockBroken {

        @Test
        void progressesMatchingQuestsAcrossInProgressCampaigns() {
            // Arrange
            fixture.initializePlayerData(playerId);
            activateCampaignQuest(FOREST_CAMPAIGN_ID, FOREST_QUEST);
            activateCampaignQuest(BUILDER_CAMPAIGN_ID, BUILDER_QUEST);
            eventRecorder.clear();

            // Act
            postBlockBroken(BlockKey.minecraft("oak_log"));

            // Assert
            assertThat(fixture.questStatuses.statusOf(playerId, FOREST_QUEST))
                    .as("matching active quest in the untracked campaign")
                    .contains(QuestStatus.READY);
            assertThat(fixture.questStatuses.statusOf(playerId, BUILDER_QUEST))
                    .as("matching active quest in the tracked campaign")
                    .contains(QuestStatus.READY);
            assertThat(eventRecorder.progressUpdatedEvents)
                    .as("one progress event should be emitted for each matching active quest")
                    .extracting(ProgressUpdatedEvent::getQuestId)
                    .containsExactlyInAnyOrder(FOREST_QUEST, BUILDER_QUEST);
            assertThat(eventRecorder.questReadyEvents)
                    .as("both completed objectives should emit ready events")
                    .extracting(QuestReadyEvent::getQuestId)
                    .containsExactlyInAnyOrder(FOREST_QUEST, BUILDER_QUEST);
            assertThat(fixture.campaignState.getTrackedCampaignId(playerId))
                    .as("parallel quest progress should preserve the selected campaign")
                    .contains(BUILDER_CAMPAIGN_ID);
        }

        @Test
        void ignoresANonMatchingObjective() {
            // Arrange
            fixture.initializePlayerData(playerId);
            activateCampaignQuest(FOREST_CAMPAIGN_ID, FOREST_QUEST);
            eventRecorder.clear();

            // Act
            postBlockBroken(BlockKey.minecraft("stone"));

            // Assert
            assertThat(fixture.questStatuses.statusOf(playerId, FOREST_QUEST))
                    .as("quest should stay active when the broken block does not match its objective")
                    .contains(QuestStatus.ACTIVE);
            assertThat(eventRecorder.allEvents())
                    .as("a non-matching block should emit no campaign progress events")
                    .isEmpty();
        }
    }

    /** Starts a campaign and activates its unlocked quest through the real interaction event. */
    private void activateCampaignQuest(CampaignId campaignId, QuestId questId) {
        fixture.campaignLifecycle.interact(playerId, campaignId);
        fixture.eventBus.post(new QuestInteractionEvent(playerId, questId));
    }

    private void postBlockBroken(BlockKey sourceKey) {
        fixture.eventBus.post(new BlockBrokenEvent(playerId,
                new BlockSource(sourceKey, sourceKey.equals(BlockKey.minecraft("oak_log")), false)));
    }

    private static Campaign forestCampaign() {
        return campaign(FOREST_CAMPAIGN_ID, FOREST_QUEST, List.of());
    }

    private static Campaign builderCampaign() {
        return campaign(BUILDER_CAMPAIGN_ID, BUILDER_QUEST, List.of());
    }

    private static Campaign followUpCampaign() {
        CampaignRequirement requirement = new CampaignRequirement();
        requirement.setType(CampaignType.CAMPAIGN_COMPLETED);
        requirement.setCampaign(FOREST_CAMPAIGN_ID);
        return campaign(FOLLOW_UP_CAMPAIGN_ID, FOLLOW_UP_QUEST, List.of(requirement));
    }

    private static Campaign campaign(CampaignId campaignId, QuestId finalQuest,
            List<CampaignRequirement> requirements) {
        Completion completion = new Completion();
        completion.setFinalQuest(finalQuest);

        Campaign campaign = new Campaign();
        campaign.setId(campaignId);
        campaign.setName(campaignId.value());
        campaign.setQuests(List.of(finalQuest));
        campaign.setRequirements(requirements);
        campaign.setCompletion(completion);
        return campaign;
    }

    private static Quest quest(QuestId questId, String objectiveTitle, BlockKey sourceKey) {
        Objective objective = new BlockObjective(ObjectiveKey.of(objectiveTitle), objectiveTitle,
                sourceKey, REQUIRED_BLOCKS);

        return Quest.builder()
                .id(questId)
                .name(questId.value())
                .questType(QuestType.FARMING)
                .objectives(List.of(objective))
                .requirements(List.of())
                .build();
    }

    /** Records domain events emitted by the real EventBus during one scenario. */
    public static final class CampaignEventRecorder {
        private final List<ProgressUpdatedEvent> progressUpdatedEvents = new ArrayList<>();
        private final List<QuestReadyEvent> questReadyEvents = new ArrayList<>();
        private final List<QuestCompletedEvent> questCompletedEvents = new ArrayList<>();
        private final List<CampaignCompletedEvent> campaignCompletedEvents = new ArrayList<>();
        private final List<CampaignAvailableEvent> campaignAvailableEvents = new ArrayList<>();

        @Subscribe
        public void onProgressUpdated(ProgressUpdatedEvent event) {
            progressUpdatedEvents.add(event);
        }

        @Subscribe
        public void onQuestReady(QuestReadyEvent event) {
            questReadyEvents.add(event);
        }

        @Subscribe
        public void onQuestCompleted(QuestCompletedEvent event) {
            questCompletedEvents.add(event);
        }

        @Subscribe
        public void onCampaignCompleted(CampaignCompletedEvent event) {
            campaignCompletedEvents.add(event);
        }

        @Subscribe
        public void onCampaignAvailable(CampaignAvailableEvent event) {
            campaignAvailableEvents.add(event);
        }

        private List<Object> allEvents() {
            List<Object> events = new ArrayList<>();
            events.addAll(progressUpdatedEvents);
            events.addAll(questReadyEvents);
            events.addAll(questCompletedEvents);
            events.addAll(campaignCompletedEvents);
            events.addAll(campaignAvailableEvents);
            return List.copyOf(events);
        }

        private void clear() {
            progressUpdatedEvents.clear();
            questReadyEvents.clear();
            questCompletedEvents.clear();
            campaignCompletedEvents.clear();
            campaignAvailableEvents.clear();
        }
    }
}
