package io.github.kevinkowalczyk.adventara.quest.bukkit.tracker;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.bukkit.tracker.sidebar.QuestSidebarLayout;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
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
    void sidebarQuest_ShouldUseStoredProgressWhileTheQuestIsActive() {
        QuestSidebarLayout.SidebarQuest quest = PlayerQuestTracker.sidebarQuest(
                defend, Map.of(ObjectiveKey.of("zombies"), 3), false);

        assertThat(quest.objectives()).extracting(QuestSidebarLayout.SidebarObjective::current)
                .containsExactly(3, 0);
    }

    @Test
    void sidebarQuest_ShouldShowEveryObjectiveDoneOnceTheQuestIsReady() {
        // Progress is dropped when a quest becomes ready.
        QuestSidebarLayout.SidebarQuest quest = PlayerQuestTracker.sidebarQuest(defend, Map.of(), true);

        assertThat(quest.objectives()).extracting(QuestSidebarLayout.SidebarObjective::current)
                .containsExactly(8, 4);
    }
}
