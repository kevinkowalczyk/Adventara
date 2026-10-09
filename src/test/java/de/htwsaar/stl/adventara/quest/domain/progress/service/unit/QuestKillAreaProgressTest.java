package de.htwsaar.stl.adventara.quest.domain.progress.service.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.events.progress.EntityKillEvent;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ProgressObjective;
import de.htwsaar.stl.adventara.quest.domain.model.objective.QuestArea;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.ProgressMileStoneChecker;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import de.htwsaar.stl.adventara.quest.domain.service.QuestService;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.listener.QuestProgressListener;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.service.QuestProgressServiceImpl;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class QuestKillAreaProgressTest {
    private final EventBus bus = new EventBus();
    private final QuestProgressCache cache = mock(QuestProgressCache.class);
    private final QuestService quests = mock(QuestService.class);
    private final QuestProgressServiceImpl service = new QuestProgressServiceImpl(
            cache, mock(QuestProgressDao.class), quests, bus, mock(ProgressMileStoneChecker.class));
    private final QuestProgressListener listener = new QuestProgressListener(bus, service);

    @BeforeEach
    void setUp() {
        listener.init();
    }

    @ParameterizedTest
    @CsvSource({
            "world, 0, 0, 1",
            "world, 5, 5, 1",
            "world, 6, 6, 1",
            "world, 6, 8, 1",
            "world, 10, 0, 1",
            "world, -10, 0, 1",
            "world, 0, 10, 1",
            "world, 0, -10, 1",
            "world, 10.01, 0, 0",
            "world, -10.01, 0, 0",
            "world, 0, 10.01, 0",
            "world, 0, -10.01, 0",
            "world, 8, 8, 0",
            "other, 5, 5, 0"
    })
    void killEvent_ShouldUseEnemyPositionAndCheckEachObjectiveIndependently(
            String world, double x, double z, int expected
    ) {
        // Arrange
        UUID player = UUID.randomUUID();
        var quest = new Quest();
        quest.setObjectives(List.of(
                scoped("village", QuestTargetType.GOBLIN, new QuestArea("world", 0, 0, 10)),
                scoped("overlap", QuestTargetType.GOBLIN, new QuestArea("world", 0, 0, 10)),
                scoped("completed", QuestTargetType.GOBLIN, new QuestArea("world", 0, 0, 10)),
                scoped("forest", QuestTargetType.GOBLIN, new QuestArea("world", 25, 25, 5)),
                scoped("archer", QuestTargetType.ARCHER, new QuestArea("world", 0, 0, 10)),
                new ProgressObjective("anywhere", "Any goblin", QuestTargetType.GOBLIN, 20)));
        var progress = new QuestProgress(new HashMap<>(Map.of("completed", 20)), new HashMap<>());
        var secondQuest = new Quest();

        secondQuest.setObjectives(
                List.of(
                        scoped("second", QuestTargetType.GOBLIN, new QuestArea("other", 0, 0, 10))
                )
        );

        var secondProgress = new QuestProgress(new HashMap<>(), new HashMap<>());
        when(cache.getAll(player)).thenReturn(Map.of("first", progress, "second", secondProgress));
        when(quests.getQuest("first")).thenReturn(quest);
        when(quests.getQuest("second")).thenReturn(secondQuest);

        // Act
        bus.post(new EntityKillEvent(player, Optional.of(QuestTargetType.GOBLIN), Optional.empty(),
                new WorldPosition(world, x, z)));

        // Assert
        assertThat(progress.getProgress("village")).isEqualTo(expected);
        assertThat(progress.getProgress("overlap")).isEqualTo(expected);
        assertThat(progress.getProgress("completed")).isEqualTo(20);
        assertThat(progress.getProgress("forest")).isZero();
        assertThat(progress.getProgress("archer")).isZero();
        assertThat(progress.getProgress("anywhere")).isEqualTo(1);
        assertThat(secondProgress.getProgress("second")).isEqualTo(world.equals("other") ? 1 : 0);
    }

    @Test
    void registerProgress_ShouldKeepScopedObjectivesUnchangedWithoutPosition() {
        // Arrange
        var objective = scoped("village", QuestTargetType.GOBLIN,
                new QuestArea("world", 0, 0, 10));
        var progress = new QuestProgress(new HashMap<>(), new HashMap<>());

        // Act
        boolean changed = progress.registerProgress(QuestTargetType.GOBLIN, List.of(objective));

        // Assert
        assertThat(changed).isFalse();
        assertThat(progress.getProgress("village")).isZero();
    }

    private ProgressObjective scoped(String key, QuestTargetType target, QuestArea area) {
        return new ProgressObjective(key, key, target, 20, Optional.of(area));
    }
}
