package io.github.kevinkowalczyk.adventara.questui.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.questui.bukkit.tracker.sidebar.QuestSidebarLayout;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PlayerQuestTrackerTest {

    private final Quest defend = Quest.builder().id(QuestId.of("defend")).name("Defend Ashwood")
            .objectives(List.of(
                    new EntityKillObjective(ObjectiveKey.of("zombies"), "Repel zombies", EnemyKey.minecraft("zombie"), 8),
                    new EntityKillObjective(ObjectiveKey.of("skeletons"), "Defeat skeletons", EnemyKey.minecraft("skeleton"), 4)))
            .build();

    @Test
    void usesStoredProgressWhileTheQuestIsActive() {
        // Act
        QuestSidebarLayout.SidebarQuest quest = PlayerQuestTracker.sidebarQuest(
                defend, Map.of(ObjectiveKey.of("zombies"), 3), false);

        // Assert
        assertThat(quest.objectives()).extracting(QuestSidebarLayout.SidebarObjective::current)
                .containsExactly(3, 0);
    }

    @Test
    void showsEveryObjectiveDoneOnceTheQuestIsReady() {
        // Arrange
        // Progress is dropped when a quest becomes ready.

        // Act
        QuestSidebarLayout.SidebarQuest quest = PlayerQuestTracker.sidebarQuest(defend, Map.of(), true);

        // Assert
        assertThat(quest.objectives()).extracting(QuestSidebarLayout.SidebarObjective::current)
                .containsExactly(8, 4);
    }
}
