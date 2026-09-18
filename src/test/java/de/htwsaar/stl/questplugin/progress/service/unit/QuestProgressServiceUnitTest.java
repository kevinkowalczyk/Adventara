package de.htwsaar.stl.questplugin.progress.service.unit;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.events.progress.ObjectiveProgressMilestoneEvent;
import de.htwsaar.stl.questplugin.progress.cache.QuestProgressCache;
import de.htwsaar.stl.questplugin.progress.database.QuestProgressDao;
import de.htwsaar.stl.questplugin.progress.milestone.ProgressMileStoneChecker;
import de.htwsaar.stl.questplugin.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressServiceImpl;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuestProgressServiceUnitTest {

    @InjectMocks
    QuestProgressServiceImpl questProgressService;

    @Mock
    QuestProgressCache questProgressCache;

    @Mock
    EventBus eventBus;

    @Mock
    QuestProgressDao questProgressDao;

    @Mock
    QuestService questService;

    @Mock
    ProgressMileStoneChecker milestoneChecker;

    @Test
    void createProgress_ShouldCreateEmptyProgressForAllObjectives() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";

        Objective objective1 = new Objective();
        objective1.setKey("Kill Zombies");
        Objective objective2 = new Objective();
        objective2.setKey("Collect Items");

        Quest quest = new Quest();
        quest.setObjectives(List.of(objective1, objective2));

        when(questService.getQuest(questName))
                .thenReturn(quest);

        questProgressService.createProgress(player, questName);

        ArgumentCaptor<QuestProgress> captor =
                ArgumentCaptor.forClass(QuestProgress.class);

        verify(questProgressCache)
                .put(eq(player), eq(questName), captor.capture());

        assertThat(captor.getValue().asMap())
                .containsExactlyInAnyOrderEntriesOf(
                        Map.of(
                                "Kill Zombies", 0,
                                "Collect Items", 0
                        )
                );
    }

    @Test
    void getTracker_ShouldReturnCachedProgress() {
        UUID player = UUID.randomUUID();

        QuestProgress progress = new QuestProgress(Map.of("Kill", 5), Map.of());

        when(questProgressCache.get(player, "TestQuest"))
                .thenReturn(Optional.of(progress));

        QuestProgress result = questProgressService.getTracker(player, "TestQuest").orElseThrow();

        assertThat(result).isSameAs(progress);
    }

    @Test
    public void getProgress_ShouldReturnProgressMap() {
        UUID player = UUID.randomUUID();
        QuestProgress progress = new QuestProgress(Map.of("Zombie", 5), Map.of());

        when(questProgressCache.get(player, "TestQuest"))
                .thenReturn(Optional.of(progress));

        Map<String, Integer> result = questProgressService.getProgress(player, "TestQuest");

        assertThat(result.get("Zombie")).isEqualTo(5);
    }

    @Test
    void quest_ShouldSendHalfProgress_WhenObjectiveReachesHalf() {
        UUID player = UUID.randomUUID();

        Objective objective = new Objective();
        objective.setKey("Kill Zombies");
        objective.setTitle("Kill Zombies");
        objective.setAmount(10);
        objective.setTarget(QuestTargetType.GOBLIN);

        Quest quest = new Quest();
        quest.setId("TestQuest");
        quest.setName("TestQuest");
        quest.setObjectives(List.of(objective));

        QuestProgress tracker = new QuestProgress(
                new HashMap<>(Map.of("Kill Zombies", 4)),
                new HashMap<>(Map.of())
        );

        when(milestoneChecker.check(5, 10))
                .thenReturn(Optional.of(QuestProgressMileStone.HALF));

        when(questProgressCache.getAll(player))
                .thenReturn(Map.of(
                        "TestQuest",
                        tracker
                ));

        when(questService.getQuest("TestQuest"))
                .thenReturn(quest);

        questProgressService.handleProgress(
                player,
                QuestTargetType.GOBLIN
        );

        ArgumentCaptor<ObjectiveProgressMilestoneEvent> captor =
                ArgumentCaptor.forClass(ObjectiveProgressMilestoneEvent.class);

        verify(eventBus)
                .post(captor.capture());

        ObjectiveProgressMilestoneEvent event = captor.getValue();

        assertThat(event.getPlayer())
                .isEqualTo(player);

        assertThat(event.getQuestKey())
                .isEqualTo("TestQuest");

        assertThat(event.getObjectiveTitle())
                .isEqualTo("Kill Zombies");

        assertThat(event.getCurrentProgress())
                .isEqualTo(5);

        assertThat(event.getRequiredProgress())
                .isEqualTo(10);
    }

    @Test
    void handleProgress_ShouldUpdateCache() {
        UUID player = UUID.randomUUID();

        QuestProgress tracker = mock(QuestProgress.class);

        when(questProgressCache.getAll(player))
                .thenReturn(Map.of("TestQuest", tracker));

        Quest quest = mock(Quest.class);

        when(questService.getQuest("TestQuest"))
                .thenReturn(quest);

        when(quest.getObjectives())
                .thenReturn(List.of());

        questProgressService.handleProgress(
                player,
                QuestTargetType.ARCHER
        );

        verify(tracker)
                .registerProgress(any(), any());
    }

    @Test
    void handleProgress_ShouldMarkPlayerDirty_WhenProgressChanges() {
        UUID player = UUID.randomUUID();
        QuestProgress progress = mock(QuestProgress.class);
        Quest quest = questWithObjective("Kill Zombies", 10, QuestTargetType.GOBLIN);

        when(questProgressCache.getAll(player)).thenReturn(Map.of("TestQuest", progress));
        when(questService.getQuest("TestQuest")).thenReturn(quest);
        when(progress.registerProgress(QuestTargetType.GOBLIN, quest.getObjectives())).thenReturn(true);
        when(milestoneChecker.check(anyInt(), eq(10))).thenReturn(Optional.empty());

        questProgressService.handleProgress(player, QuestTargetType.GOBLIN);

        verify(questProgressCache).markDirty(player);
    }

    @Test
    void handleProgress_ShouldMarkPlayerDirty_WhenMilestoneChanges() {
        UUID player = UUID.randomUUID();
        QuestProgress progress = mock(QuestProgress.class);
        Quest quest = questWithObjective("Kill Zombies", 10, QuestTargetType.GOBLIN);

        when(questProgressCache.getAll(player)).thenReturn(Map.of("TestQuest", progress));
        when(questService.getQuest("TestQuest")).thenReturn(quest);
        when(progress.getProgress("Kill Zombies")).thenReturn(5);
        when(milestoneChecker.check(5, 10)).thenReturn(Optional.of(QuestProgressMileStone.HALF));

        questProgressService.handleProgress(player, QuestTargetType.ARCHER);

        verify(progress).updateMilestone("Kill Zombies", QuestProgressMileStone.HALF);
        verify(questProgressCache).markDirty(player);
    }

    @Test
    void handleProgress_ShouldNotMarkPlayerDirty_WhenNothingChanges() {
        UUID player = UUID.randomUUID();
        QuestProgress progress = mock(QuestProgress.class);
        Quest quest = questWithObjective("Kill Zombies", 10, QuestTargetType.GOBLIN);

        when(questProgressCache.getAll(player)).thenReturn(Map.of("TestQuest", progress));
        when(questService.getQuest("TestQuest")).thenReturn(quest);
        when(milestoneChecker.check(anyInt(), eq(10))).thenReturn(Optional.empty());

        questProgressService.handleProgress(player, QuestTargetType.ARCHER);

        verify(questProgressCache, never()).markDirty(player);
    }

    @Test
    void handleProgress_ShouldSkipOrphanedProgressWhenQuestDefinitionIsMissing() {
        // Arrange
        UUID player = UUID.randomUUID();
        String removedQuestName = "Removed Quest";
        QuestProgress orphanedProgress = mock(QuestProgress.class);

        when(questProgressCache.getAll(player)).thenReturn(Map.of(removedQuestName, orphanedProgress));
        when(questService.getQuest(removedQuestName)).thenReturn(null);

        // Act / Assert
        assertThatCode(() -> questProgressService.handleProgress(player, QuestTargetType.DIRT))
                .as("a persisted progress entry for a removed quest should not interrupt progress handling")
                .doesNotThrowAnyException();

        // Assert
        verifyNoInteractions(orphanedProgress, milestoneChecker, eventBus);
        verify(questProgressCache, never()).markDirty(player);
    }

    private Quest questWithObjective(String key, int amount, QuestTargetType target) {
        Objective objective = new Objective();
        objective.setKey(key);
        objective.setAmount(amount);
        objective.setTarget(target);

        Quest quest = new Quest();
        quest.setId("TestQuest");
        quest.setName("TestQuest");
        quest.setObjectives(List.of(objective));
        return quest;
    }
}
