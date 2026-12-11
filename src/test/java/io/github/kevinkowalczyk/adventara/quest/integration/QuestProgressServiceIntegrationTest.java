package io.github.kevinkowalczyk.adventara.quest.integration;

import io.github.kevinkowalczyk.adventara.testsupport.QuestStatusSetup;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.exploration.domain.events.StructureDiscoveredEvent;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.EntityKillEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.NpcInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.testsupport.QuestDefinitionFixtures;
import io.github.kevinkowalczyk.adventara.testsupport.QuestServicesFixture;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.Getter;
import org.greenrobot.eventbus.Subscribe;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Objective progress of active quests on the real event bus, with the village-story quests and no Spring. */
public class QuestProgressServiceIntegrationTest {

    private static final QuestId GATHER_TIMBER_QUEST_ID = QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID;
    private static final QuestId DEFEND_WATCH_QUEST_ID = QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID;
    private static final QuestId DISCOVER_ANCIENT_CITY_QUEST_ID = QuestDefinitionFixtures.DISCOVER_ANCIENT_CITY_QUEST_ID;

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

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final QuestServicesFixture quests = QuestServicesFixture.daoIntegrationQuests(database);

    private final UUID player = UUID.randomUUID();
    private final ProgressEventListener eventListener = new ProgressEventListener();

    @BeforeEach
    void setUp() {
        PlayerLogins.login(quests.logins, player);
        quests.eventBus.register(eventListener);
    }

    @Nested
    class StartTracking {

        @Test
        void startsTheTrackerWithZeroProgressForEachObjective() {
            // Act
            quests.progress.startTracking(player, DEFEND_WATCH_QUEST_ID);

            // Assert
            assertThat(quests.progress.progressOf(player, DEFEND_WATCH_QUEST_ID))
                    .as("progress should have been created with zero progress")
                    .containsExactlyInAnyOrderEntriesOf(Map.of(
                            NIGHT_PATROL_OBJECTIVE_KEY, INITIAL_PROGRESS
                    ));
        }
    }

    @Nested
    class QuestInteraction {

        @Test
        void activatesTheQuestAndCreatesItsProgress() {
            // Act
            activateTimberQuest();

            // Assert
            assertThat(quests.progress.progressOf(player, GATHER_TIMBER_QUEST_ID))
                    .containsExactlyInAnyOrderEntriesOf(Map.of(
                            OAK_LOGS_OBJECTIVE_KEY, INITIAL_PROGRESS
                    ));
        }
    }

    @Nested
    class EntityKill {

        @Test
        void increasesTheProgressOfTheMatchingObjective() {
            // Arrange
            prepareActiveDefendQuest();

            // Act
            entityProgress(EnemyKey.minecraft("zombie"), UPDATED_PATROL_PROGRESS);

            // Assert
            assertThat(quests.progress.progressOf(player, DEFEND_WATCH_QUEST_ID))
                    .containsExactlyInAnyOrderEntriesOf(Map.of(
                            NIGHT_PATROL_OBJECTIVE_KEY, UPDATED_PATROL_PROGRESS
                    ));

            assertThat(eventListener.getProgressUpdatedEvents())
                    .extracting(ProgressUpdatedEvent::getQuestId)
                    .containsExactly(DEFEND_WATCH_QUEST_ID, DEFEND_WATCH_QUEST_ID);
        }

        @Test
        void keepsAnIncompleteQuestActiveWithItsProgress() {
            // Arrange
            prepareActiveDefendQuest();

            // Act
            entityProgress(EnemyKey.minecraft("zombie"), PARTIAL_PATROL_PROGRESS);

            // Assert
            assertThat(quests.statusQuery.statusOf(player, DEFEND_WATCH_QUEST_ID))
                    .contains(QuestStatus.ACTIVE);
            assertThat(quests.progress.progressOf(player, DEFEND_WATCH_QUEST_ID))
                    .containsEntry(NIGHT_PATROL_OBJECTIVE_KEY, PARTIAL_PATROL_PROGRESS);
            assertThat(eventListener.getReadyEvents()).isEmpty();
        }
    }

    @Nested
    class BlockBreak {

        @Test
        void becomesReadyAndDropsItsProgressWhenTheObjectiveIsComplete() {
            // Arrange
            activateTimberQuest();

            // Act
            blockProgress(new BlockTagKey("minecraft:logs"), REQUIRED_TIMBER_PROGRESS);

            // Assert
            assertThat(quests.progress.progressOf(player, GATHER_TIMBER_QUEST_ID)).isEmpty();
            assertThat(quests.statusQuery.statusOf(player, GATHER_TIMBER_QUEST_ID))
                    .contains(QuestStatus.READY);
            assertThat(eventListener.getReadyEvents())
                    .extracting(QuestReadyEvent::getQuestId)
                    .containsExactly(GATHER_TIMBER_QUEST_ID);
        }

        @Test
        void ignoresQuestsThatAreNotActive() {
            // Act
            blockProgress(new BlockTagKey("minecraft:logs"), PARTIAL_TIMBER_PROGRESS);

            // Assert
            assertThat(quests.progress.progressOf(player, GATHER_TIMBER_QUEST_ID)).isEmpty();
            assertThat(eventListener.getProgressUpdatedEvents()).isEmpty();
            assertThat(eventListener.getReadyEvents()).isEmpty();
        }
    }

    @Nested
    class Milestones {

        @Test
        void storesTheHalfMilestoneAndPublishesItsEvent() {
            // Arrange
            activateTimberQuest();

            // Act
            blockProgress(new BlockTagKey("minecraft:logs"), HALF_TIMBER_PROGRESS);

            // Assert
            QuestProgress questProgress = quests.progressStore
                    .get(player, GATHER_TIMBER_QUEST_ID)
                    .orElseThrow();

            assertThat(questProgress.hasReachedMilestone(
                    OAK_LOGS_OBJECTIVE_KEY,
                    QuestProgressMileStone.HALF
            )).isTrue();

            assertThat(eventListener.getMilestoneEvents())
                    .extracting(ObjectiveProgressMilestoneEvent::getQuestProgressMileStone)
                    .containsExactly(QuestProgressMileStone.HALF);
        }
    }

    @Nested
    class StructureDiscovery {

        @Test
        void countsOnlyTheMatchingStructuresUntilTheQuestIsReady() {
            // Arrange
            QuestStatusSetup.put(quests.statusStore, player, DISCOVER_ANCIENT_CITY_QUEST_ID, QuestStatus.ACTIVE);
            quests.progress.startTracking(player, DISCOVER_ANCIENT_CITY_QUEST_ID);

            // Act
            postDiscovery(StructureType.ANCIENT_CITY, FIRST_STRUCTURE_KEY);
            postDiscovery(StructureType.VILLAGE, SECOND_STRUCTURE_KEY);

            // Assert
            assertThat(quests.progress.progressOf(player, DISCOVER_ANCIENT_CITY_QUEST_ID))
                    .as("only the matching structure type should advance the YAML exploration quest")
                    .containsExactlyEntriesOf(Map.of(
                            ANCIENT_CITY_OBJECTIVE_KEY,
                            FIRST_DISCOVERY_PROGRESS
                    ));
            assertThat(quests.statusQuery.statusOf(player, DISCOVER_ANCIENT_CITY_QUEST_ID))
                    .as("one of two required ancient cities should leave the quest active")
                    .contains(QuestStatus.ACTIVE);

            // Act
            postDiscovery(StructureType.ANCIENT_CITY, SECOND_STRUCTURE_KEY);

            // Assert
            assertThat(quests.statusQuery.statusOf(player, DISCOVER_ANCIENT_CITY_QUEST_ID))
                    .as("the second matching discovery should make the exploration quest ready")
                    .contains(QuestStatus.READY);
            assertThat(eventListener.getReadyEvents())
                    .extracting(QuestReadyEvent::getQuestId)
                    .contains(DISCOVER_ANCIENT_CITY_QUEST_ID);
        }
    }

    @Nested
    class OnEntityKill {

        @ParameterizedTest
        @CsvSource({"world, 0, 0, 1", "world, 6, 8, 1", "world, 10.01, 0, 0",
                "world, 8, 8, 0", "other, 0, 0, 0"})
        void checksTheConfiguredArea(String world, double x, double z, int expected) {
            // Arrange
            prepareActiveDefendQuest();

            // Act
            quests.progress.onEntityKill(player, EnemyKey.minecraft("zombie"),
                    new WorldPosition(world, x, z));

            // Assert
            assertThat(quests.progress.currentProgress(player, DEFEND_WATCH_QUEST_ID,
                    NIGHT_PATROL_OBJECTIVE_KEY)).isEqualTo(expected);
            assertThat(eventListener.getProgressUpdatedEvents()).hasSize(expected);
            assertThat(quests.statusQuery.statusOf(player, DEFEND_WATCH_QUEST_ID))
                    .contains(QuestStatus.ACTIVE);
        }

        @Test
        void publishesReadyOnceWhenTheQuestIsCompleted() {
            // Arrange
            prepareActiveDefendQuest();
            WorldPosition position = new WorldPosition("world", 0, 0);

            // Act
            for (int kill = 0; kill < 7; kill++) {
                quests.progress.onEntityKill(player, EnemyKey.minecraft("zombie"), position);
            }

            // Assert
            assertThat(quests.statusQuery.statusOf(player, DEFEND_WATCH_QUEST_ID))
                    .contains(QuestStatus.READY);
            assertThat(quests.progress.progressOf(player, DEFEND_WATCH_QUEST_ID)).isEmpty();
            assertThat(eventListener.getProgressUpdatedEvents()).hasSize(6);
            assertThat(eventListener.getReadyEvents()).extracting(QuestReadyEvent::getQuestId)
                    .containsExactly(DEFEND_WATCH_QUEST_ID);
        }
    }

    private void activateTimberQuest() {
        quests.eventBus.post(new NpcInteractionEvent(
                player,
                GATHER_TIMBER_QUEST_ID,
                NpcId.of(MINER_NPC_ID)
        ));

        assertThat(quests.statusQuery.statusOf(player, GATHER_TIMBER_QUEST_ID))
                .as("the miner should unlock and accept the timber quest in one interaction")
                .contains(QuestStatus.ACTIVE);
    }

    private void prepareActiveDefendQuest() {
        QuestStatusSetup.put(quests.statusStore, player, DEFEND_WATCH_QUEST_ID, QuestStatus.ACTIVE);
        quests.progress.startTracking(player, DEFEND_WATCH_QUEST_ID);
    }

    private void entityProgress(EnemyKey type, int amount) {
        for (int progress = INITIAL_PROGRESS; progress < amount; progress++) {
            quests.eventBus.post(new EntityKillEvent(player, type,
                    new WorldPosition("world", 0, 0)));
        }
    }

    private void blockProgress(BlockTagKey type, int amount) {
        for (int progress = INITIAL_PROGRESS; progress < amount; progress++) {
            quests.eventBus.post(new BlockBrokenEvent(player, new BlockSource(BlockKey.minecraft("oak_log"), true, false)));
        }
    }

    private void postDiscovery(StructureType type, long structureKey) {
        quests.eventBus.post(new StructureDiscoveredEvent(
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
