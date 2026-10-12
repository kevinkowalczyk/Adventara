package de.htwsaar.stl.adventara.quest.bukkit.tracker;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.quest.bukkit.tracker.sidebar.QuestSidebarLayout;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.EntityKillObjective;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PlayerQuestTrackerTest {

    private final Quest defend = Quest.builder().id("defend").name("Defend Ashwood")
            .objectives(List.of(
                    new EntityKillObjective("zombies", "Repel zombies", EnemyKey.minecraft("zombie"), 8),
                    new EntityKillObjective("skeletons", "Defeat skeletons", EnemyKey.minecraft("skeleton"), 4)))
            .build();

    @Test
    void sidebarQuest_ShouldUseStoredProgressWhileTheQuestIsActive() {
        QuestSidebarLayout.SidebarQuest quest = PlayerQuestTracker.sidebarQuest(
                defend, Map.of("zombies", 3), false);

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
