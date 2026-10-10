package de.htwsaar.stl.adventara.quest.domain.progress.service.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import de.htwsaar.stl.adventara.gameplay.domain.model.BlockKey;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockSource;
import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.quest.domain.events.progress.ObjectiveProgressMilestoneEvent;
import de.htwsaar.stl.adventara.quest.domain.events.progress.ProgressUpdatedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.EntityKillObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.Objective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.QuestArea;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.ProgressMileStoneChecker;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.service.QuestProgressServiceImpl;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import de.htwsaar.stl.adventara.shared.domain.DomainEvent;
import java.util.*;
import java.util.stream.Collectors;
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

    private static final String QUEST_KEY = "defend_the_village_watch";
    private static final String OBJECTIVE_KEY = "night_patrol";
    private static final int REQUIRED_PROGRESS = 10;
    private static final int INITIAL_PROGRESS = 0;
    private static final int HALF_PROGRESS = REQUIRED_PROGRESS / 2;

    @InjectMocks
    private QuestProgressServiceImpl questProgressService;

    @Mock
    private QuestProgressCache questProgressCache;

    @Mock
    private DomainEventPublisher eventPublisher;

    @Mock
    private QuestProgressDao questProgressDao;

    @Mock
    private QuestService questService;

    @Mock
    private ProgressMileStoneChecker milestoneChecker;

    @Test
    void createProgress_ShouldCreateZeroProgressAndNoMilestonesForAllObjectives() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, EnemyKey.minecraft("zombie"));
        when(questService.getQuest(QUEST_KEY)).thenReturn(quest);

        // Act
        questProgressService.createProgress(playerId, QUEST_KEY);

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

    @Test
    void getTracker_ShouldReturnCachedProgress() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        QuestProgress cachedProgress = progressWith(OBJECTIVE_KEY, HALF_PROGRESS);
        when(questProgressCache.get(playerId, QUEST_KEY)).thenReturn(Optional.of(cachedProgress));

        // Act
        Optional<QuestProgress> tracker = questProgressService.getTracker(playerId, QUEST_KEY);

        // Assert
        assertThat(tracker).containsSame(cachedProgress);
    }

    @Test
    void getProgress_ShouldReturnEmptyMapWhenQuestHasNoCachedProgress() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        when(questProgressCache.get(playerId, QUEST_KEY)).thenReturn(Optional.empty());

        // Act
        Map<String, Integer> progress = questProgressService.getProgress(playerId, QUEST_KEY);

        // Assert
        assertThat(progress)
                .as("a quest without a tracker should expose no progress")
                .isEmpty();
    }

    @Test
    void deleteProgress_ShouldRemoveCachedAndPersistedProgress() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act
        questProgressService.deleteProgress(playerId, QUEST_KEY);

        // Assert
        verify(questProgressCache).removeProgress(playerId, QUEST_KEY);
        verify(questProgressDao).removeProgress(playerId, QUEST_KEY);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void handleProgress_ShouldMarkDirtyAndPublishUpdateWhenObjectiveProgressChanges(boolean entityKill) {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, EnemyKey.minecraft("zombie"));
        QuestProgress progress = progressMockFor(quest, false, true, false, entityKill);
        when(milestoneChecker.check(any(Integer.class), eq(REQUIRED_PROGRESS))).thenReturn(Optional.empty());
        givenActiveProgress(playerId, quest, progress);

        // Act
        handleProgress(playerId, EnemyKey.minecraft("zombie"), entityKill);

        // Assert
        verify(questProgressCache).markDirty(playerId);
        assertPublishedEvents(ProgressUpdatedEvent.class);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void handleProgress_ShouldMarkDirtyAndPublishMilestoneWhenMilestoneChanges(boolean entityKill) {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, EnemyKey.minecraft("zombie"));
        QuestProgress progress = progressMockFor(quest, false, false, false, entityKill);
        when(progress.getProgress(OBJECTIVE_KEY)).thenReturn(HALF_PROGRESS);
        when(progress.hasReachedMilestone(OBJECTIVE_KEY, QuestProgressMileStone.HALF)).thenReturn(false);
        when(milestoneChecker.check(HALF_PROGRESS, REQUIRED_PROGRESS))
                .thenReturn(Optional.of(QuestProgressMileStone.HALF));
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
    void handleProgress_ShouldPublishReadyOnceWhenProgressCompletesQuest(boolean entityKill) {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, EnemyKey.minecraft("zombie"));
        QuestProgress progress = progressMockFor(quest, false, true, true, entityKill);
        when(milestoneChecker.check(any(Integer.class), eq(REQUIRED_PROGRESS))).thenReturn(Optional.empty());
        givenActiveProgress(playerId, quest, progress);

        // Act
        handleProgress(playerId, EnemyKey.minecraft("zombie"), entityKill);

        // Assert
        verify(questProgressCache).markDirty(playerId);
        assertPublishedEvents(ProgressUpdatedEvent.class, QuestReadyEvent.class);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void handleProgress_ShouldNotMarkDirtyOrPublishEventsWhenNothingChanges(boolean entityKill) {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, EnemyKey.minecraft("zombie"));
        QuestProgress progress = progressMockFor(quest, false, false, false, entityKill);
        when(milestoneChecker.check(any(Integer.class), eq(REQUIRED_PROGRESS))).thenReturn(Optional.empty());
        givenActiveProgress(playerId, quest, progress);

        // Act
        handleProgress(playerId, EnemyKey.minecraft("skeleton"), entityKill);

        // Assert
        verify(questProgressCache, never()).markDirty(playerId);
        verifyNoInteractions(eventPublisher);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void handleProgress_ShouldIgnoreCachedProgressWithoutQuestDefinition(boolean entityKill) {
        // Arrange
        UUID playerId = UUID.randomUUID();
        QuestProgress orphanedProgress = org.mockito.Mockito.mock(QuestProgress.class);
        when(questProgressCache.getAll(playerId)).thenReturn(Map.of(QUEST_KEY, orphanedProgress));
        when(questService.getQuest(QUEST_KEY)).thenReturn(null);

        // Act
        handleProgress(playerId, EnemyKey.minecraft("zombie"), entityKill);

        // Assert
        verifyNoInteractions(orphanedProgress, milestoneChecker, eventPublisher);
        verify(questProgressCache, never()).markDirty(playerId);
    }

    @Test
    void completeObjective_ShouldCompleteObjectiveAndPublishProgressAndReadyEvents() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithDeliveryObjective();
        QuestProgress progress = progressWith(OBJECTIVE_KEY, INITIAL_PROGRESS);

        when(questService.getQuest(QUEST_KEY)).thenReturn(quest);
        when(questProgressCache.get(playerId, QUEST_KEY)).thenReturn(Optional.of(progress));
        when(milestoneChecker.check(REQUIRED_PROGRESS, REQUIRED_PROGRESS))
                .thenReturn(Optional.of(QuestProgressMileStone.DONE));

        // Act
        questProgressService.completeObjective(playerId, QUEST_KEY, OBJECTIVE_KEY);

        // Assert
        assertThat(progress.getProgress(OBJECTIVE_KEY))
                .as("delivery should complete the selected objective in one operation")
                .isEqualTo(REQUIRED_PROGRESS);
        assertThat(progress.getMilestone(OBJECTIVE_KEY))
                .isEqualTo(QuestProgressMileStone.DONE);
        verify(questProgressCache).markDirty(playerId);
        assertPublishedEvents(
                ObjectiveProgressMilestoneEvent.class,
                ProgressUpdatedEvent.class,
                QuestReadyEvent.class
        );
    }

    @Test
    void completeObjective_ShouldDoNothingWhenObjectiveIsAlreadyComplete() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithDeliveryObjective();
        QuestProgress progress = progressWith(OBJECTIVE_KEY, REQUIRED_PROGRESS);

        when(questService.getQuest(QUEST_KEY)).thenReturn(quest);
        when(questProgressCache.get(playerId, QUEST_KEY)).thenReturn(Optional.of(progress));

        // Act
        questProgressService.completeObjective(playerId, QUEST_KEY, OBJECTIVE_KEY);

        // Assert
        verify(questProgressCache, never()).markDirty(playerId);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void addObjectiveProgress_ShouldAccumulatePartialDeliveriesAndCapAtRequiredAmount() {
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithDeliveryObjective();
        QuestProgress progress = progressWith(OBJECTIVE_KEY, INITIAL_PROGRESS);
        when(questService.getQuest(QUEST_KEY)).thenReturn(quest);
        when(questProgressCache.get(playerId, QUEST_KEY)).thenReturn(Optional.of(progress));
        when(milestoneChecker.check(any(Integer.class), eq(REQUIRED_PROGRESS)))
                .thenReturn(Optional.empty());

        questProgressService.addObjectiveProgress(playerId, QUEST_KEY, OBJECTIVE_KEY, HALF_PROGRESS);
        assertThat(progress.getProgress(OBJECTIVE_KEY)).isEqualTo(HALF_PROGRESS);

        questProgressService.addObjectiveProgress(playerId, QUEST_KEY, OBJECTIVE_KEY, REQUIRED_PROGRESS);
        assertThat(progress.getProgress(OBJECTIVE_KEY)).isEqualTo(REQUIRED_PROGRESS);
        verify(questProgressCache, times(2)).markDirty(playerId);
        assertPublishedEvents(
                ProgressUpdatedEvent.class,
                ProgressUpdatedEvent.class,
                QuestReadyEvent.class
        );
    }

    @Test
    void addObjectiveProgress_ShouldIgnoreUnknownObjectiveWithoutCreatingProgress() {
        UUID playerId = UUID.randomUUID();
        when(questService.getQuest(QUEST_KEY)).thenReturn(questWithDeliveryObjective());

        questProgressService.addObjectiveProgress(playerId, QUEST_KEY, "missing_objective", HALF_PROGRESS);

        verify(questProgressCache, never()).markDirty(playerId);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void currentProgress_ShouldReturnZeroForMissingObjective() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        when(questProgressCache.get(playerId, QUEST_KEY))
                .thenReturn(Optional.of(progressWith(OBJECTIVE_KEY, HALF_PROGRESS)));

        // Act
        int currentProgress = questProgressService.currentProgress(playerId, QUEST_KEY, "missing_objective");

        // Assert
        assertThat(currentProgress)
                .as("an unknown objective should have no progress")
                .isZero();
    }

    @Test
    void currentProgress_ShouldReturnStoredNonZeroAmount() {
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

    @Test
    void addObjectiveProgress_ShouldChangeOnlyRequestedObjective() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String otherObjectiveKey = "other_delivery";
        QuestProgress progress = twoObjectiveProgress(otherObjectiveKey);
        givenTwoDeliveryObjectives(playerId, otherObjectiveKey, progress);
        when(milestoneChecker.check(anyInt(), eq(REQUIRED_PROGRESS))).thenReturn(Optional.empty());

        // Act
        questProgressService.addObjectiveProgress(playerId, QUEST_KEY, otherObjectiveKey, HALF_PROGRESS);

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
    void completeObjective_ShouldCompleteOnlyRequestedObjective() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String otherObjectiveKey = "other_delivery";
        QuestProgress progress = twoObjectiveProgress(otherObjectiveKey);
        givenTwoDeliveryObjectives(playerId, otherObjectiveKey, progress);
        when(milestoneChecker.check(anyInt(), eq(REQUIRED_PROGRESS))).thenReturn(Optional.empty());

        // Act
        questProgressService.completeObjective(playerId, QUEST_KEY, otherObjectiveKey);

        // Assert
        assertThat(progress.getProgress(OBJECTIVE_KEY))
                .as("completing the second objective should leave the first untouched")
                .isZero();
        assertThat(progress.getProgress(otherObjectiveKey))
                .as("the selected objective should be complete")
                .isEqualTo(REQUIRED_PROGRESS);
        verify(questProgressCache).markDirty(playerId);
    }

    @Test
    void addObjectiveProgress_ShouldIgnoreZeroAmountWithoutPublishingEvents() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        QuestProgress progress = progressWith(OBJECTIVE_KEY, INITIAL_PROGRESS);
        when(questService.getQuest(QUEST_KEY)).thenReturn(questWithDeliveryObjective());
        when(questProgressCache.get(playerId, QUEST_KEY)).thenReturn(Optional.of(progress));
        when(milestoneChecker.check(INITIAL_PROGRESS, REQUIRED_PROGRESS)).thenReturn(Optional.empty());

        // Act
        questProgressService.addObjectiveProgress(playerId, QUEST_KEY, OBJECTIVE_KEY, 0);

        // Assert
        assertThat(progress.getProgress(OBJECTIVE_KEY))
                .as("zero delivery should leave objective progress unchanged")
                .isZero();
        verify(questProgressCache, never()).markDirty(playerId);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void completeObjective_ShouldNotPublishProgressWhenTrackerDeclinesChange() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithDeliveryObjective();
        QuestProgress progress = mock(QuestProgress.class);
        when(questService.getQuest(QUEST_KEY)).thenReturn(quest);
        when(questProgressCache.get(playerId, QUEST_KEY)).thenReturn(Optional.of(progress));
        when(milestoneChecker.check(INITIAL_PROGRESS, REQUIRED_PROGRESS)).thenReturn(Optional.empty());

        // Act
        questProgressService.completeObjective(playerId, QUEST_KEY, OBJECTIVE_KEY);

        // Assert
        verify(progress).completeObjective(quest.getObjectives().getFirst());
        verify(questProgressCache, never()).markDirty(playerId);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void getQuestProgress_ShouldReturnCachedTrackers() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        QuestProgress tracker = progressWith(OBJECTIVE_KEY, HALF_PROGRESS);
        when(questProgressCache.getAll(playerId)).thenReturn(Map.of(QUEST_KEY, tracker));

        // Act
        Map<String, QuestProgress> progress = questProgressService.getQuestProgress(playerId);

        // Assert
        assertThat(progress).as("all cached quest trackers should be returned")
                .containsExactlyEntriesOf(Map.of(QUEST_KEY, tracker));
    }

    @Test
    void isCompleted_ShouldBeFalseWhenNoTrackerExists() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        when(questProgressCache.getAll(playerId)).thenReturn(Map.of());

        // Act
        boolean completed = questProgressService.isCompleted(playerId, QUEST_KEY, OBJECTIVE_KEY);

        // Assert
        assertThat(completed).as("an objective without a tracker should be incomplete").isFalse();
        verifyNoInteractions(questService);
    }

    @Test
    void isCompleted_ShouldBeFalseWhenQuestDefinitionIsMissing() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        when(questProgressCache.getAll(playerId))
                .thenReturn(Map.of(QUEST_KEY, progressWith(OBJECTIVE_KEY, REQUIRED_PROGRESS)));

        // Act
        boolean completed = questProgressService.isCompleted(playerId, QUEST_KEY, OBJECTIVE_KEY);

        // Assert
        assertThat(completed)
                .as("orphaned progress should not complete a missing quest definition")
                .isFalse();
    }

    @Test
    void isCompleted_ShouldRecognizeCompletedMatchingObjective() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        givenDeliveryProgress(playerId, REQUIRED_PROGRESS);

        // Act
        boolean completed = questProgressService.isCompleted(playerId, QUEST_KEY, OBJECTIVE_KEY);

        // Assert
        assertThat(completed).as("the requested objective should be complete at its required amount")
                .isTrue();
    }

    @Test
    void isCompleted_ShouldRejectUnknownObjectiveWhenAnotherIsDone() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        givenDeliveryProgress(playerId, REQUIRED_PROGRESS);

        // Act
        boolean completed = questProgressService.isCompleted(playerId, QUEST_KEY, "missing_objective");

        // Assert
        assertThat(completed)
                .as("a completed objective must not make another objective complete")
                .isFalse();
    }

    @Test
    void isCompleted_ShouldRejectIncompleteMatchingObjective() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        givenDeliveryProgress(playerId, HALF_PROGRESS);

        // Act
        boolean completed = questProgressService.isCompleted(playerId, QUEST_KEY, OBJECTIVE_KEY);

        // Assert
        assertThat(completed).as("partial progress should not complete an objective").isFalse();
    }

    @Test
    void handleProgress_ShouldNotIncreaseDeliveryObjective() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithDeliveryObjective();
        QuestProgress progress = progressWith(OBJECTIVE_KEY, INITIAL_PROGRESS);

        when(milestoneChecker.check(INITIAL_PROGRESS, REQUIRED_PROGRESS)).thenReturn(Optional.empty());
        givenActiveProgress(playerId, quest, progress);

        // Act
        questProgressService.handleBlockBreak(playerId, new BlockSource(BlockKey.minecraft("oak_log"), true, false));

        // Assert
        assertThat(progress.getProgress(OBJECTIVE_KEY)).isEqualTo(INITIAL_PROGRESS);
        verify(questProgressCache, never()).markDirty(playerId);
        verifyNoInteractions(eventPublisher);
    }

    private void givenActiveProgress(UUID playerId, Quest quest, QuestProgress progress) {
        when(questProgressCache.getAll(playerId)).thenReturn(Map.of(QUEST_KEY, progress));
        when(questService.getQuest(QUEST_KEY)).thenReturn(quest);
    }

    /** Adds a delivery tracker and definition with the requested current amount. */
    private void givenDeliveryProgress(UUID playerId, int amount) {
        when(questProgressCache.getAll(playerId))
                .thenReturn(Map.of(QUEST_KEY, progressWith(OBJECTIVE_KEY, amount)));
        when(questService.getQuest(QUEST_KEY)).thenReturn(questWithDeliveryObjective());
    }

    /** Provides two delivery objectives so tests can detect selection of the wrong objective. */
    private void givenTwoDeliveryObjectives(UUID playerId, String otherObjectiveKey, QuestProgress progress) {
        Quest quest = questWithDeliveryObjective();
        quest.setObjectives(List.of(
                quest.getObjectives().getFirst(),
                new DeliveryObjective(otherObjectiveKey, "Other delivery", "test_npc", "stone", REQUIRED_PROGRESS)
        ));
        when(questService.getQuest(QUEST_KEY)).thenReturn(quest);
        when(questProgressCache.get(playerId, QUEST_KEY)).thenReturn(Optional.of(progress));
    }

    private QuestProgress twoObjectiveProgress(String otherObjectiveKey) {
        return new QuestProgress(
                new HashMap<>(Map.of(OBJECTIVE_KEY, INITIAL_PROGRESS, otherObjectiveKey, INITIAL_PROGRESS)),
                new HashMap<>()
        );
    }

    @ParameterizedTest
    @CsvSource({"world, 0, 0, 1", "world, 6, 8, 1", "world, 10.01, 0, 0",
            "world, 8, 8, 0", "other, 0, 0, 0"})
    void handleEntityKill_ShouldUpdateOnlyMatchingAreaObjectives(
            String world, double x, double z, int expected) {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, EnemyKey.minecraft("zombie"));
        quest.setObjectives(List.of(new EntityKillObjective(OBJECTIVE_KEY, "Village",
                EnemyKey.minecraft("zombie"), REQUIRED_PROGRESS,
                Optional.of(new QuestArea("world", 0, 0, 10)))));
        QuestProgress progress = progressWith(OBJECTIVE_KEY, INITIAL_PROGRESS);
        givenActiveProgress(playerId, quest, progress);

        // Act
        questProgressService.handleEntityKill(playerId, EnemyKey.minecraft("zombie"),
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
    void handleEntityKill_ShouldRejectMissingDeathPosition() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act / Assert
        assertThatThrownBy(() -> questProgressService.handleEntityKill(
                playerId, EnemyKey.minecraft("zombie"), null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("deathPosition");
        verifyNoInteractions(questProgressCache, eventPublisher);
    }

    @Test
    void addObjectiveProgress_ShouldIgnoreMissingQuestDefinitions() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act
        questProgressService.addObjectiveProgress(playerId, QUEST_KEY, OBJECTIVE_KEY, 1);

        // Assert
        verifyNoInteractions(questProgressCache, eventPublisher);
    }

    @Test
    void completeObjective_ShouldIgnoreMissingQuestDefinitions() {
        // Arrange
        UUID playerId = UUID.randomUUID();

        // Act
        questProgressService.completeObjective(playerId, QUEST_KEY, OBJECTIVE_KEY);

        // Assert
        verifyNoInteractions(questProgressCache, eventPublisher);
    }

    @Test
    void completeObjective_ShouldIgnoreUnknownObjectives() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, EnemyKey.minecraft("zombie"));
        when(questService.getQuest(QUEST_KEY)).thenReturn(quest);

        // Act
        questProgressService.completeObjective(playerId, QUEST_KEY, "missing");

        // Assert
        verifyNoInteractions(questProgressCache, eventPublisher);
    }

    private void handleProgress(UUID player, EnemyKey target, boolean entityKill) {
        if (entityKill) {
            questProgressService.handleEntityKill(player, target, DEATH_POSITION);
        } else {
            questProgressService.handleBlockBreak(player, new BlockSource(BlockKey.minecraft("oak_log"), true, false));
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
        when(progress.isCompleted(quest.getObjectives()))
                .thenReturn(completedBeforeUpdate, completedAfterUpdate);
        if (entityKill) {
            when(progress.registerEntityKill(any(EnemyKey.class), eq(quest.getObjectives()),
                    eq(DEATH_POSITION))).thenReturn(progressChanged);
        } else {
            when(progress.registerBlockBreak(any(BlockSource.class), eq(quest.getObjectives())))
                    .thenReturn(progressChanged);
        }
        return progress;
    }

    private Quest questWithObjective(String objectiveKey, int requiredProgress, EnemyKey targetType) {
        Objective objective = new EntityKillObjective(objectiveKey, "Test objective", targetType, requiredProgress);

        Quest quest = new Quest();
        quest.setId(QUEST_KEY);
        quest.setObjectives(List.of(objective));
        return quest;
    }

    private Quest questWithDeliveryObjective() {
        Quest quest = new Quest();
        quest.setId(QUEST_KEY);
        quest.setObjectives(List.of(new DeliveryObjective(
                OBJECTIVE_KEY, "Deliver items", "test_npc", "oak_log", REQUIRED_PROGRESS)));
        return quest;
    }

    private QuestProgress progressWith(String objectiveKey, int currentProgress) {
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
