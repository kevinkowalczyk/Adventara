package io.github.kevinkowalczyk.adventara.quest.integration;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.exploration.domain.events.StructureDiscoveredEvent;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.EntityKillEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.NpcInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestProgressStore;
import io.github.kevinkowalczyk.adventara.quest.application.service.QuestProgressService;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.testconfig.DaoIntegrationQuestTestConfig;
import java.util.*;
import lombok.Getter;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {
        TestConfig.class,
        DaoIntegrationQuestTestConfig.class
})
public class QuestProgressServiceIntegrationTest {

    private static final QuestId GATHER_TIMBER_QUEST_ID =
            DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID;

    private static final QuestId DEFEND_WATCH_QUEST_ID =
            DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID;

    private static final QuestId DISCOVER_ANCIENT_CITY_QUEST_ID =
            DaoIntegrationQuestTestConfig.DISCOVER_ANCIENT_CITY_QUEST_ID;

    private static final ObjectiveKey OAK_LOGS_OBJECTIVE_KEY = ObjectiveKey.of("oak_logs");
    private static final ObjectiveKey NIGHT_PATROL_OBJECTIVE_KEY = ObjectiveKey.of("night_patrol");
    private static final ObjectiveKey ANCIENT_CITY_OBJECTIVE_KEY = ObjectiveKey.of("ancient_city_sites");
    private static final String MINER_NPC_ID = "miner";

    private static final int INITIAL_PROGRESS = 0;
    private static final int PARTIAL_TIMBER_PROGRESS = 4;
    private static final int HALF_TIMBER_PROGRESS = 6;
    private static final int REQUIRED_TIMBER_PROGRESS = 12;
    private static final int PARTIAL_PATROL_PROGRESS = 4;
    private static final int UPDATED_PATROL_PROGRESS = 2;
    private static final int FIRST_DISCOVERY_PROGRESS = 1;

    private static final WorldId OVERWORLD_ID =
            WorldId.of(UUID.fromString("4e5169ed-9f2b-4f55-a4ae-2cad4c0cb256"));

    private static final long FIRST_STRUCTURE_KEY = 11L;
    private static final long SECOND_STRUCTURE_KEY = 22L;

    @Autowired
    private PlayerLoginUseCase logins;

    @Autowired
    private QuestProgressService progressService;

    @Autowired
    private QuestProgressStore progressStore;

    @Autowired
    private QuestStatusQuery statusQuery;

    @Autowired
    private QuestStatusStore questStatusStore;

    @Autowired
    private EventBus eventBus;

    private UUID player;
    private ProgressEventListener eventListener;

    @BeforeEach
    void setUp() {
        player = UUID.randomUUID();
        PlayerLogins.login(logins, player);

        eventListener = new ProgressEventListener();
        eventBus.register(eventListener);
    }

    @AfterEach
    void tearDown() {
        eventBus.unregister(eventListener);
    }

    @Test
    void createProgress_ShouldCreateProgressWithZeroProgress() {
        progressService.startTracking(player, QuestId.of(DEFEND_WATCH_QUEST_ID.value()));

        assertThat(progressService.progressOf(player, QuestId.of(DEFEND_WATCH_QUEST_ID.value())))
                .as("progress should have been created with zero progress")
                .containsExactlyInAnyOrderEntriesOf(Map.of(
                        NIGHT_PATROL_OBJECTIVE_KEY, INITIAL_PROGRESS
                ));
    }

    @Test
    void questInteraction_ShouldActivateQuestAndCreateProgress() {
        activateTimberQuest();

        assertThat(progressService.progressOf(player, QuestId.of(GATHER_TIMBER_QUEST_ID.value())))
                .containsExactlyInAnyOrderEntriesOf(Map.of(
                        OAK_LOGS_OBJECTIVE_KEY, INITIAL_PROGRESS
                ));
    }

    @Test
    void entityKill_ShouldIncreaseProgressForMatchingObjective() {
        prepareActiveDefendQuest();

        entityProgress(EnemyKey.minecraft("zombie"), UPDATED_PATROL_PROGRESS);

        assertThat(progressService.progressOf(player, QuestId.of(DEFEND_WATCH_QUEST_ID.value())))
                .containsExactlyInAnyOrderEntriesOf(Map.of(
                        NIGHT_PATROL_OBJECTIVE_KEY, UPDATED_PATROL_PROGRESS
                ));

        assertThat(eventListener.getProgressUpdatedEvents())
                .extracting(ProgressUpdatedEvent::getQuestId)
                .containsExactly(DEFEND_WATCH_QUEST_ID, DEFEND_WATCH_QUEST_ID);
    }

    @Test
    void completedQuest_ShouldBecomeReadyAndRemoveProgress() {
        activateTimberQuest();

        blockProgress(new BlockTagKey("minecraft:logs"), REQUIRED_TIMBER_PROGRESS);

        assertThat(progressService.progressOf(player, QuestId.of(GATHER_TIMBER_QUEST_ID.value()))).isEmpty();
        assertThat(statusQuery.statusOf(player, QuestId.of(GATHER_TIMBER_QUEST_ID.value())))
                .contains(QuestStatus.READY);
        assertThat(eventListener.getReadyEvents())
                .extracting(QuestReadyEvent::getQuestId)
                .containsExactly(GATHER_TIMBER_QUEST_ID);
    }

    @Test
    void progressAtHalf_ShouldStoreMilestoneAndPublishEvent() {
        activateTimberQuest();

        blockProgress(new BlockTagKey("minecraft:logs"), HALF_TIMBER_PROGRESS);

        QuestProgress questProgress = progressStore
                .get(player, QuestId.of(GATHER_TIMBER_QUEST_ID.value()))
                .orElseThrow();

        assertThat(questProgress.hasReachedMilestone(
                OAK_LOGS_OBJECTIVE_KEY,
                QuestProgressMileStone.HALF
        )).isTrue();

        assertThat(eventListener.getMilestoneEvents())
                .extracting(ObjectiveProgressMilestoneEvent::getQuestProgressMileStone)
                .containsExactly(QuestProgressMileStone.HALF);
    }

    @Test
    void incompleteQuest_ShouldRemainActiveAndKeepProgress() {
        prepareActiveDefendQuest();

        entityProgress(EnemyKey.minecraft("zombie"), PARTIAL_PATROL_PROGRESS);

        assertThat(statusQuery.statusOf(player, QuestId.of(DEFEND_WATCH_QUEST_ID.value())))
                .contains(QuestStatus.ACTIVE);
        assertThat(progressService.progressOf(player, QuestId.of(DEFEND_WATCH_QUEST_ID.value())))
                .containsEntry(NIGHT_PATROL_OBJECTIVE_KEY, PARTIAL_PATROL_PROGRESS);
        assertThat(eventListener.getReadyEvents()).isEmpty();
    }

    @Test
    void progressEvent_ShouldNotCreateProgressForQuestThatIsNotActive() {
        blockProgress(new BlockTagKey("minecraft:logs"), PARTIAL_TIMBER_PROGRESS);

        assertThat(progressService.progressOf(player, QuestId.of(GATHER_TIMBER_QUEST_ID.value()))).isEmpty();
        assertThat(eventListener.getProgressUpdatedEvents()).isEmpty();
        assertThat(eventListener.getReadyEvents()).isEmpty();
    }

    @Test
    void structureDiscovery_ShouldProgressRealExplorationQuestForMatchingTargetOnly() {
        // Arrange
        questStatusStore.put(player, QuestId.of(DISCOVER_ANCIENT_CITY_QUEST_ID.value()), QuestStatus.ACTIVE);
        progressService.startTracking(player, QuestId.of(DISCOVER_ANCIENT_CITY_QUEST_ID.value()));

        // Act
        postDiscovery(StructureType.ANCIENT_CITY, FIRST_STRUCTURE_KEY);
        postDiscovery(StructureType.VILLAGE, SECOND_STRUCTURE_KEY);

        // Assert
        assertThat(progressService.progressOf(player, QuestId.of(DISCOVER_ANCIENT_CITY_QUEST_ID.value())))
                .as("only the matching structure type should advance the YAML exploration quest")
                .containsExactlyEntriesOf(Map.of(
                        ANCIENT_CITY_OBJECTIVE_KEY,
                        FIRST_DISCOVERY_PROGRESS
                ));
        assertThat(statusQuery.statusOf(player, QuestId.of(DISCOVER_ANCIENT_CITY_QUEST_ID.value())))
                .as("one of two required ancient cities should leave the quest active")
                .contains(QuestStatus.ACTIVE);

        // Act
        postDiscovery(StructureType.ANCIENT_CITY, SECOND_STRUCTURE_KEY);

        // Assert
        assertThat(statusQuery.statusOf(player, QuestId.of(DISCOVER_ANCIENT_CITY_QUEST_ID.value())))
                .as("the second matching discovery should make the exploration quest ready")
                .contains(QuestStatus.READY);
        assertThat(eventListener.getReadyEvents())
                .extracting(QuestReadyEvent::getQuestId)
                .contains(DISCOVER_ANCIENT_CITY_QUEST_ID);
    }

    @ParameterizedTest
    @CsvSource({"world, 0, 0, 1", "world, 6, 8, 1", "world, 10.01, 0, 0",
            "world, 8, 8, 0", "other, 0, 0, 0"})
    void handleEntityKill_ShouldCheckTheConfiguredArea(
            String world, double x, double z, int expected) {
        // Arrange
        prepareActiveDefendQuest();

        // Act
        progressService.onEntityKill(player, EnemyKey.minecraft("zombie"),
                new WorldPosition(world, x, z));

        // Assert
        assertThat(progressService.currentProgress(player, QuestId.of(DEFEND_WATCH_QUEST_ID.value()),
                NIGHT_PATROL_OBJECTIVE_KEY)).isEqualTo(expected);
        assertThat(eventListener.getProgressUpdatedEvents()).hasSize(expected);
        assertThat(statusQuery.statusOf(player, QuestId.of(DEFEND_WATCH_QUEST_ID.value())))
                .contains(QuestStatus.ACTIVE);
    }

    @Test
    void handleEntityKill_ShouldCompleteQuestAndPublishReadyOnce() {
        // Arrange
        prepareActiveDefendQuest();
        WorldPosition position = new WorldPosition("world", 0, 0);

        // Act
        for (int kill = 0; kill < 7; kill++) {
            progressService.onEntityKill(player, EnemyKey.minecraft("zombie"), position);
        }

        // Assert
        assertThat(statusQuery.statusOf(player, QuestId.of(DEFEND_WATCH_QUEST_ID.value())))
                .contains(QuestStatus.READY);
        assertThat(progressService.progressOf(player, QuestId.of(DEFEND_WATCH_QUEST_ID.value()))).isEmpty();
        assertThat(eventListener.getProgressUpdatedEvents()).hasSize(6);
        assertThat(eventListener.getReadyEvents()).extracting(QuestReadyEvent::getQuestId)
                .containsExactly(DEFEND_WATCH_QUEST_ID);
    }

    private void activateTimberQuest() {
        eventBus.post(new NpcInteractionEvent(
                player,
                QuestId.of(GATHER_TIMBER_QUEST_ID.value()),
                NpcId.of(MINER_NPC_ID)
        ));

        assertThat(statusQuery.statusOf(player, QuestId.of(GATHER_TIMBER_QUEST_ID.value())))
                .as("the miner should unlock and accept the timber quest in one interaction")
                .contains(QuestStatus.ACTIVE);
    }

    private void prepareActiveDefendQuest() {
        questStatusStore.put(player, QuestId.of(DEFEND_WATCH_QUEST_ID.value()), QuestStatus.ACTIVE);
        progressService.startTracking(player, QuestId.of(DEFEND_WATCH_QUEST_ID.value()));
    }

    private void entityProgress(EnemyKey type, int amount) {
        for (int progress = INITIAL_PROGRESS; progress < amount; progress++) {
            eventBus.post(new EntityKillEvent(player, type,
                    new WorldPosition("world", 0, 0)));
        }
    }

    private void blockProgress(BlockTagKey type, int amount) {
        for (int progress = INITIAL_PROGRESS; progress < amount; progress++) {
            eventBus.post(new BlockBrokenEvent(player, new BlockSource(BlockKey.minecraft("oak_log"), true, false)));
        }
    }

    private void postDiscovery(StructureType type, long structureKey) {
        eventBus.post(new StructureDiscoveredEvent(
                player,
                OVERWORLD_ID,
                type,
                structureKey
        ));
    }

    @Getter
    public static final class ProgressEventListener {

        private final List<QuestReadyEvent> readyEvents = new ArrayList<>();
        private final List<ProgressUpdatedEvent> progressUpdatedEvents = new ArrayList<>();
        private final List<ObjectiveProgressMilestoneEvent> milestoneEvents = new ArrayList<>();

        @Subscribe
        public void onProgressUpdated(ProgressUpdatedEvent event) {
            progressUpdatedEvents.add(event);
        }

        @Subscribe
        public void onMilestone(ObjectiveProgressMilestoneEvent event) {
            milestoneEvents.add(event);
        }

        @Subscribe
        public void onQuestReady(QuestReadyEvent event) {
            readyEvents.add(event);
        }
    }
}
