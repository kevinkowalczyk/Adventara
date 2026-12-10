package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.WorldPosition;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ConcreteObjectiveTest {

    private final BlockKey stone = BlockKey.minecraft("stone");
    private final EnemyKey zombie = EnemyKey.minecraft("zombie");
    private final QuestArea area = new QuestArea("world", 10, 20, 5);

    @Test
    void accessors_ShouldExposeTheCommonObjectiveContract() {
        // Arrange
        Objective block = new BlockObjective(ObjectiveKey.of("stone"), "Mine stone", stone, 8);
        Objective enemy = new EntityKillObjective(ObjectiveKey.of("zombies"), "Defeat zombies", zombie, 3);

        // Act / Assert
        assertThat(block.getKey()).isEqualTo(ObjectiveKey.of("stone"));
        assertThat(block.getTitle()).isEqualTo("Mine stone");
        assertThat(block.getAmount()).isEqualTo(8);
        assertThat(enemy.getKey()).isEqualTo(ObjectiveKey.of("zombies"));
        assertThat(enemy.getTitle()).isEqualTo("Defeat zombies");
        assertThat(enemy.getAmount()).isEqualTo(3);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
    void construct_ShouldRejectNonPositiveAmounts(int amount) {
        // Arrange / Act / Assert
        assertThatThrownBy(() -> new BlockObjective(ObjectiveKey.of("key"), "title", stone, amount))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new EntityKillObjective(ObjectiveKey.of("key"), "title", zombie, amount))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void construct_ShouldRejectMissingRequiredFields() {
        // Arrange / Act / Assert
        assertThatThrownBy(() -> new BlockObjective(null, "title", stone, 1))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new BlockObjective(ObjectiveKey.of("key"), null, stone, 1))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new BlockObjective(ObjectiveKey.of("key"), "title", null, 1))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EntityKillObjective(null, "title", zombie, 1))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EntityKillObjective(ObjectiveKey.of("key"), null, zombie, 1))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EntityKillObjective(ObjectiveKey.of("key"), "title", null, 1))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new EntityKillObjective(ObjectiveKey.of("key"), "title", zombie, 1, null))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @CsvSource({"world, 10, 20, true", "world, 15, 20, true",
            "world, 15.01, 20, false", "nether, 10, 20, false"})
    void matches_ShouldUseTheEnemyDeathSnapshotAndInclusiveArea(
            String world, double x, double z, boolean expected) {
        // Arrange
        var objective = new EntityKillObjective(ObjectiveKey.of("key"), "title", zombie, 1, Optional.of(area));
        var position = new WorldPosition(world, x, z);

        // Act
        boolean matched = objective.matches(zombie, position);

        // Assert
        assertThat(matched).isEqualTo(expected);
    }

    @Test
    void matches_ShouldRequireTheExactEnemyAndPositionOnlyForScopedObjectives() {
        // Arrange
        var scoped = new EntityKillObjective(ObjectiveKey.of("key"), "title", zombie, 1, Optional.of(area));
        var unscoped = new EntityKillObjective(ObjectiveKey.of("key"), "title", zombie, 1);
        var inside = new WorldPosition("world", 10, 20);

        // Act / Assert
        assertThat(scoped.matches(zombie, null)).isFalse();
        assertThat(scoped.matches(null, inside)).isFalse();
        assertThat(scoped.matches(EnemyKey.minecraft("husk"), inside)).isFalse();
        assertThat(unscoped.matches(zombie, null)).isTrue();
        assertThat(unscoped.matches(EnemyKey.minecraft("husk"), null)).isFalse();
        assertThat(unscoped.area()).isEmpty();
    }
}
