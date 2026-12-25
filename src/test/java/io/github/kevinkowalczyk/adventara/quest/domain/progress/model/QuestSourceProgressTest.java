package io.github.kevinkowalczyk.adventara.quest.domain.progress.model;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class QuestSourceProgressTest {

    private final BlockSource oak = new BlockSource(BlockKey.minecraft("oak_log"), true, false);
    private final EnemyKey zombie = EnemyKey.minecraft("zombie");
    private final QuestArea area = new QuestArea("world", 0, 0, 5);

    @Nested
    class RegisterBlockBreak {

        @Test
        void advancesExactAndGroupOnceAndStopsAtRequiredAmount() {
            // Arrange
            List<Objective> objectives = List.of(
                    new BlockObjective(ObjectiveKey.of("exact"), "Oak", oak.key(), 1),
                    new BlockTagObjective(ObjectiveKey.of("group"), "Wood", new BlockTagKey("minecraft:logs"), 1),
                    new BlockObjective(ObjectiveKey.of("other"), "Stone", BlockKey.minecraft("stone"), 1),
                    new EntityKillObjective(ObjectiveKey.of("enemy"), "Zombie", zombie, 1, Optional.empty()));
            var progress = tracker(objectives);

            // Act
            boolean firstChange = progress.registerBlockBreak(oak, objectives);
            boolean secondChange = progress.registerBlockBreak(oak, objectives);

            // Assert
            assertThat(firstChange).isTrue();
            assertThat(secondChange).isFalse();
            assertThat(progress.asMap()).containsExactlyInAnyOrderEntriesOf(
                    Map.of(ObjectiveKey.of("exact"), 1, ObjectiveKey.of("group"), 1, ObjectiveKey.of("other"), 0, ObjectiveKey.of("enemy"), 0));
        }

        @Test
        void ignoresDifferentBlockIdentities() {
            // Arrange
            List<Objective> objectives = List.of(
                    new BlockObjective(ObjectiveKey.of("stone"), "Stone", BlockKey.minecraft("stone"), 2));
            var progress = tracker(objectives);

            // Act
            boolean changed = progress.registerBlockBreak(oak, objectives);

            // Assert
            assertThat(changed).isFalse();
            assertThat(progress.getProgress(ObjectiveKey.of("stone"))).isZero();
        }

        @Test
        void advancesExactTargetWithoutMatchingATag() {
            // Arrange
            var glass = new BlockSource(BlockKey.minecraft("glass"), false, false);
            List<Objective> objectives = List.of(
                    new BlockObjective(ObjectiveKey.of("exact"), "Glass", glass.key(), 2),
                    new BlockTagObjective(ObjectiveKey.of("group"), "Wood", new BlockTagKey("minecraft:logs"), 2));
            var progress = tracker(objectives);

            // Act
            boolean changed = progress.registerBlockBreak(glass, objectives);

            // Assert
            assertThat(changed).isTrue();
            assertThat(progress.asMap()).containsExactlyInAnyOrderEntriesOf(Map.of(ObjectiveKey.of("exact"), 1, ObjectiveKey.of("group"), 0));
        }
    }

    @Nested
    class RegisterEntityKill {

        @ParameterizedTest
        @CsvSource({"world,0,0,1", "world,3,4,1", "world,5,0,1", "world,5.01,0,0", "nether,0,0,0"})
        void usesEachObjectivesAreaIndependently(String world, double x, double z, int scopedProgress) {
            // Arrange
            List<Objective> objectives = List.of(
                    new EntityKillObjective(ObjectiveKey.of("exact"), "Zombie", zombie, 2, Optional.of(area)),
                    new EntityKillObjective(ObjectiveKey.of("group"), "Goblin", EnemyKey.minecraft("zombie"), 2, Optional.of(area)),
                    new EntityKillObjective(ObjectiveKey.of("unrestricted"), "Zombie", zombie, 2, Optional.empty()),
                    new BlockObjective(ObjectiveKey.of("block"), "Stone", BlockKey.minecraft("stone"), 2));
            var progress = tracker(objectives);

            // Act
            boolean changed = progress.registerEntityKill(zombie, objectives, new WorldPosition(world, x, z));

            // Assert
            assertThat(changed).isTrue();
            assertThat(progress.asMap()).containsExactlyInAnyOrderEntriesOf(
                    Map.of(ObjectiveKey.of("exact"), scopedProgress, ObjectiveKey.of("group"), scopedProgress, ObjectiveKey.of("unrestricted"), 1, ObjectiveKey.of("block"), 0));
        }

        @Test
        void advancesUnmappedExactEnemyAndIgnoresDifferentEnemy() {
            // Arrange
            EnemyKey bat = EnemyKey.minecraft("bat");
            List<Objective> objectives = List.of(
                    new EntityKillObjective(ObjectiveKey.of("bat"), "Bat", bat, 2, Optional.empty()),
                    new EntityKillObjective(ObjectiveKey.of("zombie"), "Zombie", zombie, 2, Optional.empty()));
            var progress = tracker(objectives);

            // Act
            boolean changed = progress.registerEntityKill(bat, objectives, new WorldPosition("world", 0, 0));

            // Assert
            assertThat(changed).isTrue();
            assertThat(progress.asMap()).containsExactlyInAnyOrderEntriesOf(Map.of(ObjectiveKey.of("bat"), 1, ObjectiveKey.of("zombie"), 0));
        }
    }

    @Nested
    class RegisterStructureDiscovery {

        @Test
        void advancesOnlyItsActionAndStopsAtTheRequiredAmount() {
            // Arrange
            List<Objective> objectives = List.of(
                    new StructureObjective(ObjectiveKey.of("village"), "Village", StructureType.VILLAGE, 1),
                    new StructureObjective(ObjectiveKey.of("city"), "Ancient city", StructureType.ANCIENT_CITY, 1),
                    new BlockObjective(ObjectiveKey.of("block"), "Stone", BlockKey.minecraft("stone"), 1),
                    new EntityKillObjective(ObjectiveKey.of("enemy"), "Zombie", zombie, 1));
            var progress = tracker(objectives);

            // Act
            boolean firstChange = progress.registerStructureDiscovery(StructureType.VILLAGE, objectives);
            boolean secondChange = progress.registerStructureDiscovery(StructureType.VILLAGE, objectives);

            // Assert
            assertThat(firstChange).isTrue();
            assertThat(secondChange).isFalse();
            assertThat(progress.asMap()).containsExactlyInAnyOrderEntriesOf(
                    Map.of(ObjectiveKey.of("village"), 1, ObjectiveKey.of("city"), 0, ObjectiveKey.of("block"), 0, ObjectiveKey.of("enemy"), 0));
        }
    }

    /** Creates the same initialized objective counters used by the progress service. */
    private QuestProgress tracker(List<Objective> objectives) {
        Map<ObjectiveKey, Integer> counters = new HashMap<>();
        objectives.forEach(objective -> counters.put(objective.getKey(), 0));
        return new QuestProgress(counters, new HashMap<>());
    }
}
