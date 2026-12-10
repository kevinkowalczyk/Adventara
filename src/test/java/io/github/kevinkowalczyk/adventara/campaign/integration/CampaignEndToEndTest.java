package io.github.kevinkowalczyk.adventara.campaign.integration;

import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerLoadCoordinator;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignRepository;
import io.github.kevinkowalczyk.adventara.campaign.domain.CampaignStatus;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Campaign;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignRequirement;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.CampaignType;
import io.github.kevinkowalczyk.adventara.campaign.domain.model.Completion;
import io.github.kevinkowalczyk.adventara.campaign.application.service.CampaignLifecycleService;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignAvailableEvent;
import io.github.kevinkowalczyk.adventara.campaign.domain.events.CampaignCompletedEvent;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.PlayerCampaignStateReader;
import io.github.kevinkowalczyk.adventara.campaign.application.port.inbound.CampaignStatusInitializer;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.playerdata.lifecycle.PlayerDataPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestCompletedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestLifecycleService;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusInitializer;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryCampaignRepository;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import java.util.*;
import java.util.stream.Stream;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * Exercises complete gameplay paths through the real EventBus, lifecycle services,
 * caches and database-backed player-data lifecycle. YAML parsing and Bukkit event
 * translation are intentionally outside this test boundary.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
        TestConfig.class,
        CampaignEndToEndTest.FixtureConfig.class
})
public class CampaignEndToEndTest {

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

    @Autowired
    private EventBus eventBus;
    @Autowired
    private PlayerDataPersistenceService playerDataPersistenceService;

    @Autowired
    private PlayerLoadCoordinator playerLoads;
    @Autowired
    private CampaignLifecycleService campaignLifecycleService;
    @Autowired
    private PlayerCampaignStateReader campaignState;
    @Autowired
    private CampaignStatusInitializer campaignStatusInitializer;
    @Autowired
    private QuestLifecycleService questLifecycleService;
    @Autowired
    private QuestStatusQuery questStatuses;
    @Autowired
    private QuestStatusInitializer questStatusInitializer;
    @Autowired
    private CampaignRepository campaignRepository;
    @Autowired
    private QuestCatalogQuery questService;

    private UUID playerId;
    private CampaignEventRecorder eventRecorder;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        eventRecorder = new CampaignEventRecorder();
        eventBus.register(eventRecorder);
    }

    @AfterEach
    void tearDown() {
        eventBus.unregister(eventRecorder);
    }

    @Test
    void untrackedInProgressCampaignQuest_ShouldProgressAndCompleteThroughEvents() {
        // Arrange
        initializePlayerData();
        activateCampaignQuest(FOREST_CAMPAIGN_ID, FOREST_QUEST);
        campaignLifecycleService.interact(playerId, BUILDER_CAMPAIGN_ID);
        eventRecorder.clear();

        // Act
        postBlockBroken(BlockKey.minecraft("oak_log"));

        // Assert
        assertThat(questStatuses.statusOf(playerId, FOREST_QUEST))
                .as("active quest of an untracked in-progress campaign should become ready")
                .contains(QuestStatus.READY);
        assertThat(campaignState.getTrackedCampaignId(playerId))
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
        eventBus.post(new QuestInteractionEvent(playerId, FOREST_QUEST));

        // Assert
        assertThat(questStatuses.statusOf(playerId, FOREST_QUEST))
                .as("ready quest should complete through the interaction event")
                .contains(QuestStatus.COMPLETED);
        assertThat(campaignState.getCampaignStatus(playerId, FOREST_CAMPAIGN_ID))
                .as("campaign should complete when its final quest completes")
                .contains(CampaignStatus.COMPLETED);
        assertThat(campaignState.getCampaignStatus(playerId, FOLLOW_UP_CAMPAIGN_ID))
                .as("dependent campaign should become available")
                .contains(CampaignStatus.AVAILABLE);
        assertThat(campaignState.getCampaignStatus(playerId, BUILDER_CAMPAIGN_ID))
                .as("unrelated in-progress campaign should remain unchanged")
                .contains(CampaignStatus.IN_PROGRESS);
        assertThat(campaignState.getTrackedCampaignId(playerId))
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

    @Test
    void blockBrokenEvent_ShouldProgressMatchingQuestsAcrossInProgressCampaigns() {
        // Arrange
        initializePlayerData();
        activateCampaignQuest(FOREST_CAMPAIGN_ID, FOREST_QUEST);
        activateCampaignQuest(BUILDER_CAMPAIGN_ID, BUILDER_QUEST);
        eventRecorder.clear();

        // Act
        postBlockBroken(BlockKey.minecraft("oak_log"));

        // Assert
        assertThat(questStatuses.statusOf(playerId, FOREST_QUEST))
                .as("matching active quest in the untracked campaign")
                .contains(QuestStatus.READY);
        assertThat(questStatuses.statusOf(playerId, BUILDER_QUEST))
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
        assertThat(campaignState.getTrackedCampaignId(playerId))
                .as("parallel quest progress should preserve the selected campaign")
                .contains(BUILDER_CAMPAIGN_ID);
    }

    @Test
    void blockBrokenEvent_ShouldIgnoreNonMatchingObjective() {
        // Arrange
        initializePlayerData();
        activateCampaignQuest(FOREST_CAMPAIGN_ID, FOREST_QUEST);
        eventRecorder.clear();

        // Act
        postBlockBroken(BlockKey.minecraft("stone"));

        // Assert
        assertThat(questStatuses.statusOf(playerId, FOREST_QUEST))
                .as("quest should stay active when the broken block does not match its objective")
                .contains(QuestStatus.ACTIVE);
        assertThat(eventRecorder.allEvents())
                .as("a non-matching block should emit no campaign progress events")
                .isEmpty();
    }

    /** Initializes persisted/cached player state and evaluates initial campaign and quest unlocks. */
    private void initializePlayerData() {
        PlayerLogins.joinAndLoad(playerLoads, playerDataPersistenceService, playerId).join();
        questStatusInitializer.initializeMissing(playerId);
        campaignStatusInitializer.initializeMissing(playerId);
        campaignLifecycleService.unlockEligibleCampaigns(playerId);
        questLifecycleService.unlockEligible(playerId);
    }

    /** Starts a campaign and activates its unlocked quest through the real interaction event. */
    private void activateCampaignQuest(CampaignId campaignId, QuestId questId) {
        campaignLifecycleService.interact(playerId, campaignId);
        eventBus.post(new QuestInteractionEvent(playerId, questId));
    }

    private void postBlockBroken(BlockKey sourceKey) {
        eventBus.post(new BlockBrokenEvent(playerId, new BlockSource(sourceKey, sourceKey.equals(BlockKey.minecraft("oak_log")), false)));
    }

    /**
     * Test fixture with two independent campaigns sharing a WOOD objective, a campaign
     * unlocked by completing the forest campaign, and one unrelated standalone quest.
     * This topology exposes tracking, parallel progress and campaign-unlock behavior.
     */
    public static class FixtureConfig {

        @Bean
        @Primary
        CampaignRepository campaignRepository() {
            return new InMemoryCampaignRepository(
                    List.of(forestCampaign(), builderCampaign(), followUpCampaign()),
                    Set.of(STANDALONE_QUEST)
            );
        }

        @Bean
        @Primary
        QuestDefinitionSource questDefinitions() {
            return new InMemoryQuestDefinitions(List.of(
                    quest(FOREST_QUEST, FOREST_OBJECTIVE, BlockKey.minecraft("oak_log")),
                    quest(BUILDER_QUEST, BUILDER_OBJECTIVE, BlockKey.minecraft("oak_log")),
                    quest(FOLLOW_UP_QUEST, FOLLOW_UP_OBJECTIVE, BlockKey.minecraft("stone")),
                    quest(STANDALONE_QUEST, STANDALONE_OBJECTIVE, BlockKey.minecraft("stone"))
            ));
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

        private static Campaign campaign(
                CampaignId campaignId,
                QuestId finalQuest,
                List<CampaignRequirement> requirements
        ) {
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

        private static Quest quest(
                QuestId questId,
                String objectiveTitle,
                BlockKey sourceKey
        ) {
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
