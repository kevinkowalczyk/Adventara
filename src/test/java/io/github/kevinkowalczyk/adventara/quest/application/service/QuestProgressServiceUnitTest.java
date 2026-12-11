package io.github.kevinkowalczyk.adventara.quest.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestProgressStore;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventPublisher;
import io.github.kevinkowalczyk.adventara.shared.domain.DomainEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QuestProgressServiceUnitTest {

    private static final WorldPosition DEATH_POSITION = new WorldPosition("world", 0, 0);

    private static final QuestId QUEST_KEY = QuestId.of("defend_the_village_watch");
    private static final ObjectiveKey OBJECTIVE_KEY = ObjectiveKey.of("night_patrol");
    private static final int REQUIRED_PROGRESS = 10;
    private static final int INITIAL_PROGRESS = 0;
    private static final int HALF_PROGRESS = REQUIRED_PROGRESS / 2;

    @InjectMocks
    private QuestProgressService questProgressService;

    @Mock
    private QuestProgressStore questProgressCache;

    @Mock
    private DomainEventPublisher eventPublisher;


    @Mock
    private QuestCatalogQuery questService;

    @Nested
    class StartTracking {

        @Test
        void createsZeroProgressAndNoMilestonesForAllObjectives() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, EnemyKey.minecraft("zombie"));
            when(questService.getQuest(QUEST_KEY)).thenReturn(Optional.of(quest));

            // Act
            questProgressService.startTracking(playerId, QUEST_KEY);

            // Assert
            ArgumentCaptor<QuestProgress> progressCaptor = ArgumentCaptor.forClass(QuestProgress.class);
            verify(questProgressCache).put(eq(playerId), eq(QUEST_KEY), progressCaptor.capture());
            assertThat(progressCaptor.getValue().asMap())
                    .as("every objective should start without progress")
                    .containsExactlyEntriesOf(Map.of(OBJECTIVE_KEY, INITIAL_PROGRESS));
            assertThat(progressCaptor.getValue().getMilestone(OBJECTIVE_KEY))
                    .as("every objective should start without a milestone")
                    .isEqualTo(QuestProgressMileStone.NONE);
        }
    }

    @Nested
    class ProgressOf {

        @Test
        void returnsSnapshotOfCachedProgress() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            QuestProgress cachedProgress = progressWith(OBJECTIVE_KEY, HALF_PROGRESS);
            when(questProgressCache.get(playerId, QUEST_KEY)).thenReturn(Optional.of(cachedProgress));

            // Act
            Map<ObjectiveKey, Integer> progress = questProgressService.progressOf(playerId, QUEST_KEY);

            // Assert
            assertThat(progress).containsExactlyEntriesOf(Map.of(OBJECTIVE_KEY, HALF_PROGRESS));
            assertThatThrownBy(() -> progress.put(OBJECTIVE_KEY, REQUIRED_PROGRESS))
                    .as("callers must not be able to mutate the live tracker")
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void returnsEmptyMapWhenQuestHasNoCachedProgress() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            when(questProgressCache.get(playerId, QUEST_KEY)).thenReturn(Optional.empty());

            // Act
            Map<ObjectiveKey, Integer> progress = questProgressService.progressOf(playerId, QUEST_KEY);

            // Assert
            assertThat(progress)
                    .as("a quest without a tracker should expose no progress")
                    .isEmpty();
        }
    }

    @Nested
    class StopTracking {

        @Test
        void removesTrackerAndLeavesPersistedRowsToTheNextSave() {
            // Arrange
            UUID playerId = UUID.randomUUID();

            // Act
            questProgressService.stopTracking(playerId, QUEST_KEY);

            // Assert
            verify(questProgressCache).removeProgress(playerId, QUEST_KEY);
        }
    }

    @Nested
    class HandleProgress {

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void marksDirtyAndPublishesUpdateWhenObjectiveProgressChanges(boolean entityKill) {
            // Arrange
            UUID playerId = UUID.randomUUID();
            Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, EnemyKey.minecraft("zombie"));
            QuestProgress progress = progressMockFor(quest, false, true, false, entityKill);
            givenActiveProgress(playerId, quest, progress);

            // Act
            handleProgress(playerId, EnemyKey.minecraft("zombie"), entityKill);

            // Assert
            verify(questProgressCache).markDirty(playerId);
            assertPublishedEvents(ProgressUpdatedEvent.class);
        }

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void marksDirtyAndPublishesMilestoneWhenMilestoneChanges(boolean entityKill) {
            // Arrange
            UUID playerId = UUID.randomUUID();
            Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, EnemyKey.minecraft("zombie"));
            QuestProgress progress = progressMockFor(quest, false, false, false, entityKill);
            when(progress.getProgress(OBJECTIVE_KEY)).thenReturn(HALF_PROGRESS);
            when(progress.hasReachedMilestone(OBJECTIVE_KEY, QuestProgressMileStone.HALF)).thenReturn(false);
            givenActiveProgress(playerId, quest, progress);

            // Act
            handleProgress(playerId, EnemyKey.minecraft("zombie"), entityKill);

            // Assert
            verify(progress).updateMilestone(OBJECTIVE_KEY, QuestProgressMileStone.HALF);
            verify(questProgressCache).markDirty(playerId);
            assertPublishedEvents(ObjectiveProgressMilestoneEvent.class);
        }

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void publishesReadyOnceWhenProgressCompletesQuest(boolean entityKill) {
            // Arrange
            UUID playerId = UUID.randomUUID();
            Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, EnemyKey.minecraft("zombie"));
            QuestProgress progress = progressMockFor(quest, false, true, true, entityKill);
            givenActiveProgress(playerId, quest, progress);

            // Act
            handleProgress(playerId, EnemyKey.minecraft("zombie"), entityKill);

            // Assert
            verify(questProgressCache).markDirty(playerId);
            assertPublishedEvents(ProgressUpdatedEvent.class, QuestReadyEvent.class);
        }

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void doesNotMarkDirtyOrPublishEventsWhenNothingChanges(boolean entityKill) {
            // Arrange
            UUID playerId = UUID.randomUUID();
            Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, EnemyKey.minecraft("zombie"));
            QuestProgress progress = progressMockFor(quest, false, false, false, entityKill);
            givenActiveProgress(playerId, quest, progress);

            // Act
            handleProgress(playerId, EnemyKey.minecraft("skeleton"), entityKill);

            // Assert
            verify(questProgressCache, never()).markDirty(playerId);
            verifyNoInteractions(eventPublisher);
        }

        @ParameterizedTest
        @ValueSource(booleans = {false, true})
        void ignoresCachedProgressWithoutQuestDefinition(boolean entityKill) {
            // Arrange
            UUID playerId = UUID.randomUUID();
            QuestProgress orphanedProgress = org.mockito.Mockito.mock(QuestProgress.class);
            when(questProgressCache.getAll(playerId)).thenReturn(new PlayerQuestProgress(playerId, Map.of(QUEST_KEY, orphanedProgress)));
            when(questService.getQuest(QUEST_KEY)).thenReturn(Optional.empty());

            // Act
            handleProgress(playerId, EnemyKey.minecraft("zombie"), entityKill);

            // Assert
            verifyNoInteractions(orphanedProgress, eventPublisher);
            verify(questProgressCache, never()).markDirty(playerId);
        }
    }

    @Nested
    class OnBlockBreak {

        @Test
        void doesNotIncreaseDeliveryObjective() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            Quest quest = questWithDeliveryObjective();
            QuestProgress progress = progressWith(OBJECTIVE_KEY, INITIAL_PROGRESS);
            givenActiveProgress(playerId, quest, progress);

            // Act
            questProgressService.onBlockBreak(playerId, new BlockSource(BlockKey.minecraft("oak_log"), true, false));

            // Assert
            assertThat(progress.getProgress(OBJECTIVE_KEY)).isEqualTo(INITIAL_PROGRESS);
            verify(questProgressCache, never()).markDirty(playerId);
            verifyNoInteractions(eventPublisher);
        }
    }

    @Nested
    class AddDeliveryProgress {

        @Test
        void accumulatesPartialDeliveriesAndCapsAtRequiredAmount() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            Quest quest = questWithDeliveryObjective();
            QuestProgress progress = progressWith(OBJECTIVE_KEY, INITIAL_PROGRESS);
            when(questService.getQuest(QUEST_KEY)).thenReturn(Optional.of(quest));
            when(questProgressCache.get(playerId, QUEST_KEY)).thenReturn(Optional.of(progress));

            // Act
            questProgressService.addDeliveryProgress(playerId, QUEST_KEY, OBJECTIVE_KEY, HALF_PROGRESS);

            // Assert
            assertThat(progress.getProgress(OBJECTIVE_KEY)).isEqualTo(HALF_PROGRESS);

            // Act
            questProgressService.addDeliveryProgress(playerId, QUEST_KEY, OBJECTIVE_KEY, REQUIRED_PROGRESS);

            // Assert
            assertThat(progress.getProgress(OBJECTIVE_KEY)).isEqualTo(REQUIRED_PROGRESS);
            verify(questProgressCache, times(2)).markDirty(playerId);
            assertPublishedEvents(
                    ObjectiveProgressMilestoneEvent.class,
                    ProgressUpdatedEvent.class,
                    ObjectiveProgressMilestoneEvent.class,
                    ProgressUpdatedEvent.class,
                    QuestReadyEvent.class
            );
        }

        @Test
        void ignoresUnknownObjectiveWithoutCreatingProgress() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            when(questService.getQuest(QUEST_KEY)).thenReturn(Optional.of(questWithDeliveryObjective()));

            // Act
            questProgressService.addDeliveryProgress(playerId, QUEST_KEY, ObjectiveKey.of("missing_objective"), HALF_PROGRESS);

            // Assert
            verify(questProgressCache, never()).markDirty(playerId);
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void changesOnlyRequestedObjective() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            ObjectiveKey otherObjectiveKey = ObjectiveKey.of("other_delivery");
            QuestProgress progress = twoObjectiveProgress(otherObjectiveKey);
            givenTwoDeliveryObjectives(playerId, otherObjectiveKey, progress);

            // Act
            questProgressService.addDeliveryProgress(playerId, QUEST_KEY, otherObjectiveKey, HALF_PROGRESS);

            // Assert
            assertThat(progress.getProgress(OBJECTIVE_KEY))
                    .as("the first objective should remain unchanged")
                    .isZero();
            assertThat(progress.getProgress(otherObjectiveKey))
                    .as("only the selected objective should gain progress")
                    .isEqualTo(HALF_PROGRESS);
            verify(questProgressCache).markDirty(playerId);
        }

        @Test
        void ignoresZeroAmountWithoutPublishingEvents() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            QuestProgress progress = progressWith(OBJECTIVE_KEY, INITIAL_PROGRESS);
            when(questService.getQuest(QUEST_KEY)).thenReturn(Optional.of(questWithDeliveryObjective()));
            when(questProgressCache.get(playerId, QUEST_KEY)).thenReturn(Optional.of(progress));

            // Act
            questProgressService.addDeliveryProgress(playerId, QUEST_KEY, OBJECTIVE_KEY, 0);

            // Assert
            assertThat(progress.getProgress(OBJECTIVE_KEY))
                    .as("zero delivery should leave objective progress unchanged")
                    .isZero();
            verify(questProgressCache, never()).markDirty(playerId);
            verifyNoInteractions(eventPublisher);
        }

        @Test
        void ignoresMissingQuestDefinitions() {
            // Arrange
            UUID playerId = UUID.randomUUID();

            // Act
            questProgressService.addDeliveryProgress(playerId, QUEST_KEY, OBJECTIVE_KEY, 1);

            // Assert
            verifyNoInteractions(questProgressCache, eventPublisher);
        }
    }

    @Nested
    class CurrentProgress {

        @Test
        void returnsZeroForMissingObjective() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            when(questProgressCache.get(playerId, QUEST_KEY))
                    .thenReturn(Optional.of(progressWith(OBJECTIVE_KEY, HALF_PROGRESS)));

            // Act
            int currentProgress = questProgressService.currentProgress(playerId, QUEST_KEY, ObjectiveKey.of("missing_objective"));

            // Assert
            assertThat(currentProgress)
                    .as("an unknown objective should have no progress")
                    .isZero();
        }

        @Test
        void returnsStoredNonZeroAmount() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            when(questProgressCache.get(playerId, QUEST_KEY))
                    .thenReturn(Optional.of(progressWith(OBJECTIVE_KEY, HALF_PROGRESS)));

            // Act
            int currentProgress = questProgressService.currentProgress(playerId, QUEST_KEY, OBJECTIVE_KEY);

            // Assert
            assertThat(currentProgress)
                    .as("current progress should preserve the stored amount")
                    .isEqualTo(HALF_PROGRESS);
        }
    }

    @Nested
    class AllProgressOf {

        @Test
        void returnsSnapshotsOfCachedTrackers() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            QuestProgress tracker = progressWith(OBJECTIVE_KEY, HALF_PROGRESS);
            when(questProgressCache.getAll(playerId)).thenReturn(new PlayerQuestProgress(playerId, Map.of(QUEST_KEY, tracker)));

            // Act
            PlayerQuestProgress progress = questProgressService.allProgressOf(playerId);

            // Assert
            assertThat(progress.quests()).as("all cached quest trackers should be returned")
                    .containsOnlyKeys(QUEST_KEY);
            assertThat(progress.amountsOf(QUEST_KEY)).as("objective counts should be returned as a snapshot")
                    .containsExactlyEntriesOf(Map.of(OBJECTIVE_KEY, HALF_PROGRESS));
            assertThat(progress.find(QUEST_KEY)).as("returned trackers should be independent copies")
                    .isPresent()
                    .get()
                    .isNotSameAs(tracker);
        }
    }

    @Nested
    class OnEntityKill {

        @ParameterizedTest
        @CsvSource({"world, 0, 0, 1", "world, 6, 8, 1", "world, 10.01, 0, 0",
                "world, 8, 8, 0", "other, 0, 0, 0"})
        void updatesOnlyMatchingAreaObjectives(
                String world, double x, double z, int expected) {
            // Arrange
            UUID playerId = UUID.randomUUID();
            Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, EnemyKey.minecraft("zombie"))
                    .toBuilder()
                    .objectives(List.of(new EntityKillObjective(OBJECTIVE_KEY, "Village",
                            EnemyKey.minecraft("zombie"), REQUIRED_PROGRESS,
                            Optional.of(new QuestArea("world", 0, 0, 10)))))
                    .build();
            QuestProgress progress = progressWith(OBJECTIVE_KEY, INITIAL_PROGRESS);
            givenActiveProgress(playerId, quest, progress);

            // Act
            questProgressService.onEntityKill(playerId, EnemyKey.minecraft("zombie"),
                    new WorldPosition(world, x, z));

            // Assert
            assertThat(progress.getProgress(OBJECTIVE_KEY)).isEqualTo(expected);
            verify(questProgressCache, times(expected)).markDirty(playerId);
            if (expected == 1) {
                assertPublishedEvents(ProgressUpdatedEvent.class);
            } else {
                verifyNoInteractions(eventPublisher);
            }
        }

        @Test
        void rejectsMissingDeathPosition() {
            // Arrange
            UUID playerId = UUID.randomUUID();

            // Act & Assert
            assertThatThrownBy(() -> questProgressService.onEntityKill(
                    playerId, EnemyKey.minecraft("zombie"), null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessage("deathPosition");

            // Assert
            verifyNoInteractions(questProgressCache, eventPublisher);
        }
    }

    private void givenActiveProgress(UUID playerId, Quest quest, QuestProgress progress) {
        when(questProgressCache.getAll(playerId)).thenReturn(new PlayerQuestProgress(playerId, Map.of(QUEST_KEY, progress)));
        when(questService.getQuest(QUEST_KEY)).thenReturn(Optional.of(quest));
    }

    /** Adds a delivery tracker and definition with the requested current amount. */
    private void givenDeliveryProgress(UUID playerId, int amount) {
        when(questProgressCache.getAll(playerId))
                .thenReturn(new PlayerQuestProgress(playerId, Map.of(QUEST_KEY, progressWith(OBJECTIVE_KEY, amount))));
        when(questService.getQuest(QUEST_KEY)).thenReturn(Optional.of(questWithDeliveryObjective()));
    }

    /** Provides two delivery objectives so tests can detect selection of the wrong objective. */
    private void givenTwoDeliveryObjectives(UUID playerId, ObjectiveKey otherObjectiveKey, QuestProgress progress) {
        Quest deliveryQuest = questWithDeliveryObjective();
        Quest quest = deliveryQuest.toBuilder()
                .objectives(List.of(
                        deliveryQuest.objectives().getFirst(),
                        new DeliveryObjective(otherObjectiveKey, "Other delivery", NpcId.of("test_npc"), "stone",
                                REQUIRED_PROGRESS)))
                .build();
        when(questService.getQuest(QUEST_KEY)).thenReturn(Optional.of(quest));
        when(questProgressCache.get(playerId, QUEST_KEY)).thenReturn(Optional.of(progress));
    }

    private QuestProgress twoObjectiveProgress(ObjectiveKey otherObjectiveKey) {
        return new QuestProgress(
                new HashMap<>(Map.of(OBJECTIVE_KEY, INITIAL_PROGRESS, otherObjectiveKey, INITIAL_PROGRESS)),
                new HashMap<>()
        );
    }

    private void handleProgress(UUID player, EnemyKey target, boolean entityKill) {
        if (entityKill) {
            questProgressService.onEntityKill(player, target, DEATH_POSITION);
        } else {
            questProgressService.onBlockBreak(player, new BlockSource(BlockKey.minecraft("oak_log"), true, false));
        }
    }

    private QuestProgress progressMockFor(
            Quest quest,
            boolean completedBeforeUpdate,
            boolean progressChanged,
            boolean completedAfterUpdate,
            boolean entityKill
    ) {
        QuestProgress progress = org.mockito.Mockito.mock(QuestProgress.class);
        when(progress.isCompleted(quest.objectives()))
                .thenReturn(completedBeforeUpdate, completedAfterUpdate);
        if (entityKill) {
            when(progress.registerEntityKill(any(EnemyKey.class), eq(quest.objectives()),
                    eq(DEATH_POSITION))).thenReturn(progressChanged);
        } else {
            when(progress.registerBlockBreak(any(BlockSource.class), eq(quest.objectives())))
                    .thenReturn(progressChanged);
        }
        return progress;
    }

    private Quest questWithObjective(ObjectiveKey objectiveKey, int requiredProgress, EnemyKey targetType) {
        Objective objective = new EntityKillObjective(objectiveKey, "Test objective", targetType, requiredProgress);

        return Quest.builder()
                .id(QUEST_KEY)
                .objectives(List.of(objective))
                .build();
    }

    private Quest questWithDeliveryObjective() {
        return Quest.builder()
                .id(QUEST_KEY)
                .objectives(List.of(new DeliveryObjective(
                        OBJECTIVE_KEY, "Deliver items", NpcId.of("test_npc"), "oak_log", REQUIRED_PROGRESS)))
                .build();
    }

    private QuestProgress progressWith(ObjectiveKey objectiveKey, int currentProgress) {
        return new QuestProgress(
                new HashMap<>(Map.of(objectiveKey, currentProgress)),
                new HashMap<>()
        );
    }

    private void assertPublishedEvents(Class<?>... expectedEventTypes) {
        ArgumentCaptor<DomainEvent> eventCaptor = ArgumentCaptor.forClass(DomainEvent.class);
        verify(eventPublisher, times(expectedEventTypes.length)).publish(eventCaptor.capture());

        List<Class<?>> actualEventTypes = eventCaptor.getAllValues().stream()
                .map(event -> (Class<?>) event.getClass())
                .collect(Collectors.toList());

        List<Class<?>> expectedTypes = List.of(expectedEventTypes);

        assertThat(actualEventTypes)
                .as("progress handling should publish the expected domain events")
                .containsExactlyElementsOf(expectedTypes);
    }
}
