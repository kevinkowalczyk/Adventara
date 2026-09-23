package de.htwsaar.stl.questplugin.progress.service.unit;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.progress.ObjectiveProgressMilestoneEvent;
import de.htwsaar.stl.questplugin.events.progress.ProgressUpdatedEvent;
import de.htwsaar.stl.questplugin.events.status.QuestReadyEvent;
import de.htwsaar.stl.questplugin.progress.cache.QuestProgressCache;
import de.htwsaar.stl.questplugin.progress.database.QuestProgressDao;
import de.htwsaar.stl.questplugin.progress.milestone.ProgressMileStoneChecker;
import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressServiceImpl;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.model.objective.Objective;
import de.htwsaar.stl.questplugin.quest.model.objective.ProgressObjective;
import de.htwsaar.stl.questplugin.quest.model.objective.DeliveryObjective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuestProgressServiceUnitTest {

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
    private EventBus eventBus;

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
        Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, QuestTargetType.GOBLIN);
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

    @Test
    void handleProgress_ShouldMarkDirtyAndPublishUpdateWhenObjectiveProgressChanges() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, QuestTargetType.GOBLIN);
        QuestProgress progress = progressMockFor(quest, false, true, false);
        when(milestoneChecker.check(any(Integer.class), eq(REQUIRED_PROGRESS))).thenReturn(Optional.empty());
        givenActiveProgress(playerId, quest, progress);

        // Act
        questProgressService.handleProgress(playerId, QuestTargetType.GOBLIN);

        // Assert
        verify(questProgressCache).markDirty(playerId);
        assertPublishedEvents(ProgressUpdatedEvent.class);
    }

    @Test
    void handleProgress_ShouldMarkDirtyAndPublishMilestoneWhenMilestoneChanges() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, QuestTargetType.GOBLIN);
        QuestProgress progress = progressMockFor(quest, false, false, false);
        when(progress.getProgress(OBJECTIVE_KEY)).thenReturn(HALF_PROGRESS);
        when(progress.hasReachedMilestone(OBJECTIVE_KEY, QuestProgressMileStone.HALF)).thenReturn(false);
        when(milestoneChecker.check(HALF_PROGRESS, REQUIRED_PROGRESS))
                .thenReturn(Optional.of(QuestProgressMileStone.HALF));
        givenActiveProgress(playerId, quest, progress);

        // Act
        questProgressService.handleProgress(playerId, QuestTargetType.GOBLIN);

        // Assert
        verify(progress).updateMilestone(OBJECTIVE_KEY, QuestProgressMileStone.HALF);
        verify(questProgressCache).markDirty(playerId);
        assertPublishedEvents(ObjectiveProgressMilestoneEvent.class);
    }

    @Test
    void handleProgress_ShouldPublishReadyOnceWhenProgressCompletesQuest() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, QuestTargetType.GOBLIN);
        QuestProgress progress = progressMockFor(quest, false, true, true);
        when(milestoneChecker.check(any(Integer.class), eq(REQUIRED_PROGRESS))).thenReturn(Optional.empty());
        givenActiveProgress(playerId, quest, progress);

        // Act
        questProgressService.handleProgress(playerId, QuestTargetType.GOBLIN);

        // Assert
        verify(questProgressCache).markDirty(playerId);
        assertPublishedEvents(ProgressUpdatedEvent.class, QuestReadyEvent.class);
    }

    @Test
    void handleProgress_ShouldNotMarkDirtyOrPublishEventsWhenNothingChanges() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        Quest quest = questWithObjective(OBJECTIVE_KEY, REQUIRED_PROGRESS, QuestTargetType.GOBLIN);
        QuestProgress progress = progressMockFor(quest, false, false, false);
        when(milestoneChecker.check(any(Integer.class), eq(REQUIRED_PROGRESS))).thenReturn(Optional.empty());
        givenActiveProgress(playerId, quest, progress);

        // Act
        questProgressService.handleProgress(playerId, QuestTargetType.ARCHER);

        // Assert
        verify(questProgressCache, never()).markDirty(playerId);
        verifyNoInteractions(eventBus);
    }

    @Test
    void handleProgress_ShouldIgnoreCachedProgressWithoutQuestDefinition() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        QuestProgress orphanedProgress = org.mockito.Mockito.mock(QuestProgress.class);
        when(questProgressCache.getAll(playerId)).thenReturn(Map.of(QUEST_KEY, orphanedProgress));
        when(questService.getQuest(QUEST_KEY)).thenReturn(null);

        // Act
        questProgressService.handleProgress(playerId, QuestTargetType.GOBLIN);

        // Assert
        verifyNoInteractions(orphanedProgress, milestoneChecker, eventBus);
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
        verifyNoInteractions(eventBus);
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
        verifyNoInteractions(eventBus);
    }

    @Test
    void currentProgress_ShouldReturnZeroForMissingObjective() {
        UUID playerId = UUID.randomUUID();
        when(questProgressCache.get(playerId, QUEST_KEY))
                .thenReturn(Optional.of(progressWith(OBJECTIVE_KEY, HALF_PROGRESS)));

        assertThat(questProgressService.currentProgress(playerId, QUEST_KEY, "missing_objective"))
                .isZero();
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
        questProgressService.handleProgress(playerId, QuestTargetType.WOOD);

        // Assert
        assertThat(progress.getProgress(OBJECTIVE_KEY)).isEqualTo(INITIAL_PROGRESS);
        verify(questProgressCache, never()).markDirty(playerId);
        verifyNoInteractions(eventBus);
    }

    private void givenActiveProgress(UUID playerId, Quest quest, QuestProgress progress) {
        when(questProgressCache.getAll(playerId)).thenReturn(Map.of(QUEST_KEY, progress));
        when(questService.getQuest(QUEST_KEY)).thenReturn(quest);
    }

    private QuestProgress progressMockFor(
            Quest quest,
            boolean completedBeforeUpdate,
            boolean progressChanged,
            boolean completedAfterUpdate
    ) {
        QuestProgress progress = org.mockito.Mockito.mock(QuestProgress.class);
        when(progress.isCompleted(quest.getObjectives()))
                .thenReturn(completedBeforeUpdate, completedAfterUpdate);
        when(progress.registerProgress(any(QuestTargetType.class), eq(quest.getObjectives())))
                .thenReturn(progressChanged);
        return progress;
    }

    private Quest questWithObjective(String objectiveKey, int requiredProgress, QuestTargetType targetType) {
        Objective objective = new ProgressObjective(objectiveKey, "Test objective", targetType, requiredProgress);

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
        ArgumentCaptor<Object> eventCaptor = ArgumentCaptor.forClass(Object.class);
        verify(eventBus, times(expectedEventTypes.length)).post(eventCaptor.capture());

        List<Class<?>> actualEventTypes = eventCaptor.getAllValues().stream()
                .map(event -> (Class<?>) event.getClass())
                .collect(Collectors.toList());

        List<Class<?>> expectedTypes = List.of(expectedEventTypes);

        assertThat(actualEventTypes)
                .as("progress handling should publish the expected domain events")
                .containsExactlyElementsOf(expectedTypes);
    }
}
