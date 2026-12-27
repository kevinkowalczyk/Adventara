package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class ConcreteObjectiveTest {

    private final BlockKey stone = BlockKey.minecraft("stone");
    private final EnemyKey zombie = EnemyKey.minecraft("zombie");
    private final ItemKey pickaxe = new ItemKey("minecraft:iron_pickaxe");
    private final QuestArea area = new QuestArea("world", 10, 20, 5);

    @Nested
    class Accessors {

        @Test
        void exposeTheCommonObjectiveContract() {
            // Arrange
            Objective block = new BlockObjective(ObjectiveKey.of("stone"), "Mine stone", stone, 8);
            Objective enemy = new EntityKillObjective(ObjectiveKey.of("zombies"), "Defeat zombies", zombie, 3);
            Objective craft = new CraftItemObjective(ObjectiveKey.of("pickaxes"), "Craft pickaxes", pickaxe, 3);

            // Assert
            assertThat(block.getKey()).isEqualTo(ObjectiveKey.of("stone"));
            assertThat(block.getTitle()).isEqualTo("Mine stone");
            assertThat(block.getAmount()).isEqualTo(8);
            assertThat(enemy.getKey()).isEqualTo(ObjectiveKey.of("zombies"));
            assertThat(enemy.getTitle()).isEqualTo("Defeat zombies");
            assertThat(enemy.getAmount()).isEqualTo(3);
            assertThat(craft.getKey()).isEqualTo(ObjectiveKey.of("pickaxes"));
            assertThat(craft.getTitle()).isEqualTo("Craft pickaxes");
            assertThat(craft.getAmount()).isEqualTo(3);
        }
    }

    @Nested
    class Construct {

        @ParameterizedTest
        @ValueSource(ints = {0, -1, Integer.MIN_VALUE})
        void rejectsNonPositiveAmounts(int amount) {
            // Act & Assert
            assertThatThrownBy(() -> new BlockObjective(ObjectiveKey.of("key"), "title", stone, amount))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new EntityKillObjective(ObjectiveKey.of("key"), "title", zombie, amount))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new CraftItemObjective(ObjectiveKey.of("key"), "title", pickaxe, amount))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void rejectsMissingRequiredFields() {
            // Act & Assert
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
            assertThatThrownBy(() -> new CraftItemObjective(null, "title", pickaxe, 1))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new CraftItemObjective(ObjectiveKey.of("key"), null, pickaxe, 1))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new CraftItemObjective(ObjectiveKey.of("key"), "title", null, 1))
                    .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class Matches {

        @ParameterizedTest
        @CsvSource({"world, 10, 20, true", "world, 15, 20, true",
                "world, 15.01, 20, false", "nether, 10, 20, false"})
        void usesTheEnemyDeathSnapshotAndInclusiveArea(String world, double x, double z, boolean expected) {
            // Arrange
            var objective = new EntityKillObjective(ObjectiveKey.of("key"), "title", zombie, 1, Optional.of(area));
            var position = new WorldPosition(world, x, z);

            // Act
            boolean matched = objective.matches(zombie, position);

            // Assert
            assertThat(matched).isEqualTo(expected);
        }

        @Test
        void requiresTheExactEnemyAndPositionOnlyForScopedObjectives() {
            // Arrange
            var scoped = new EntityKillObjective(ObjectiveKey.of("key"), "title", zombie, 1, Optional.of(area));
            var unscoped = new EntityKillObjective(ObjectiveKey.of("key"), "title", zombie, 1);
            var inside = new WorldPosition("world", 10, 20);

            // Act
            boolean scopedWithoutPosition = scoped.matches(zombie, null);
            boolean scopedWithoutEnemy = scoped.matches(null, inside);
            boolean scopedWithOtherEnemy = scoped.matches(EnemyKey.minecraft("husk"), inside);
            boolean unscopedWithoutPosition = unscoped.matches(zombie, null);
            boolean unscopedWithOtherEnemy = unscoped.matches(EnemyKey.minecraft("husk"), null);

            // Assert
            assertThat(scopedWithoutPosition).isFalse();
            assertThat(scopedWithoutEnemy).isFalse();
            assertThat(scopedWithOtherEnemy).isFalse();
            assertThat(unscopedWithoutPosition).isTrue();
            assertThat(unscopedWithOtherEnemy).isFalse();
            assertThat(unscoped.area()).isEmpty();
        }
    }
}
