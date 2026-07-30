package de.htwsaar.stl.questplugin.progress.service.unit;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.progress.cache.QuestProgressCache;
import de.htwsaar.stl.questplugin.progress.database.QuestProgressDao;

import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressServiceImpl;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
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

    @Test
    void createProgress_ShouldCreateEmptyProgressForAllObjectives() {
        UUID player = UUID.randomUUID();
        String questName = "TestQuest";

        Objective objective1 = new Objective();
        objective1.setTitle("Kill Zombies");
        Objective objective2 = new Objective();
        objective2.setTitle("Collect Items");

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

        QuestProgress progress = new QuestProgress(Map.of("Kill", 5));

        when(questProgressCache.get(player, "TestQuest"))
                .thenReturn(Optional.of(progress));

        QuestProgress result = questProgressService.getTracker(player, "TestQuest");

        assertThat(result).isSameAs(progress);
    }

    @Test
    public void getProgress_ShouldReturnProgressMap() {
        UUID player = UUID.randomUUID();
        QuestProgress progress = new QuestProgress(Map.of("Zombie", 5));

        when(questProgressCache.get(player, "TestQuest"))
                .thenReturn(Optional.of(progress));

        Map<String, Integer> result = questProgressService.getProgress(player, "TestQuest");

        assertThat(result.get("Zombie")).isEqualTo(5);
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

        when(quest.getName())
                .thenReturn("TestQuest");

        questProgressService.handleProgress(
                player,
                QuestTargetType.ARCHER
        );

        verify(tracker)
                .registerProgress(any(), any());

        verify(questProgressCache)
                .put(player, "TestQuest", tracker);
    }
}