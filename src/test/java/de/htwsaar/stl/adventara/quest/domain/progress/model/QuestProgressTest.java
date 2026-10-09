package de.htwsaar.stl.adventara.quest.domain.progress.model;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.gameplay.domain.model.EnemyKey;
import de.htwsaar.stl.adventara.quest.domain.model.WorldPosition;
import de.htwsaar.stl.adventara.quest.domain.model.objective.EntityKillObjective;
import de.htwsaar.stl.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class QuestProgressTest {
    private final EntityKillObjective objective =
            new EntityKillObjective("kill", "Goblins", EnemyKey.minecraft("zombie"), 5);

    @Test
    void registerEntityKill_ShouldReportAnUnrestrictedProgressChange() {
        // Arrange
        var progress = tracker(0);

        // Act
        boolean changed = progress.registerEntityKill(EnemyKey.minecraft("zombie"), List.of(objective), new WorldPosition("world", 0, 0));

        // Assert
        assertThat(changed).isTrue();
        assertThat(progress.getProgress("kill")).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void increaseProgress_ShouldIgnoreNonPositiveAmounts(int amount) {
        // Arrange
        var progress = tracker(0);

        // Act
        boolean changed = progress.increaseProgress(objective, amount);

        // Assert
        assertThat(changed).isFalse();
        assertThat(progress.getProgress("kill")).isZero();
    }

    @Test
    void increaseProgress_ShouldKeepCompletedObjectivesUnchanged() {
        // Arrange
        var progress = tracker(5);

        // Act
        boolean changed = progress.increaseProgress(objective, 1);

        // Assert
        assertThat(changed).isFalse();
        assertThat(progress.getProgress("kill")).isEqualTo(5);
    }

    @Test
    void completeObjective_ShouldReportNoChangeWhenAlreadyComplete() {
        // Arrange
        var progress = tracker(5);

        // Act
        boolean changed = progress.completeObjective(objective);

        // Assert
        assertThat(changed).isFalse();
        assertThat(progress.getProgress("kill")).isEqualTo(5);
    }

    @Test
    void asMapOrEmpty_ShouldExposeExistingProgressAndHandleMissingTrackers() {
        // Arrange
        var progress = tracker(2);

        // Act
        var existing = QuestProgress.asMapOrEmpty(progress);
        var missing = QuestProgress.asMapOrEmpty(null);

        // Assert
        assertThat(existing).containsExactlyEntriesOf(Map.of("kill", 2));
        assertThat(missing).isEmpty();
    }

    @Test
    void updateMilestone_ShouldNotStoreAnUnreachedMilestone() {
        // Arrange
        var progress = tracker(0);

        // Act
        progress.updateMilestone("kill", QuestProgressMileStone.NONE);

        // Assert
        assertThat(progress.snapshot().milestones()).isEmpty();
        assertThat(progress.getMilestone("kill")).isEqualTo(QuestProgressMileStone.NONE);
    }

    private QuestProgress tracker(int current) {
        return new QuestProgress(new HashMap<>(Map.of("kill", current)), new HashMap<>());
    }
}
