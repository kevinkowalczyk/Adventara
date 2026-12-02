package io.github.kevinkowalczyk.adventara.quest.domain.progress.model;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockTagKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.quest.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.Objective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.QuestArea;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class QuestSourceProgressTest {

    private final BlockSource oak = new BlockSource(BlockKey.minecraft("oak_log"), true, false);
    private final EnemyKey zombie = EnemyKey.minecraft("zombie");
    private final QuestArea area = new QuestArea("world", 0, 0, 5);

    @Test
    void blockBreak_ShouldAdvanceExactAndGroupOnceAndStopAtRequiredAmount() {
        // Arrange
        List<Objective> objectives = List.of(
                new BlockObjective("exact", "Oak", oak.key(), 1),
                new BlockTagObjective("group", "Wood", new BlockTagKey("minecraft:logs"), 1),
                new BlockObjective("other", "Stone", BlockKey.minecraft("stone"), 1),
                new EntityKillObjective("enemy", "Zombie", zombie, 1, Optional.empty()));
        var progress = tracker(objectives);

        // Act
        boolean firstChange = progress.registerBlockBreak(oak, objectives);
        boolean secondChange = progress.registerBlockBreak(oak, objectives);

        // Assert
        assertThat(firstChange).isTrue();
        assertThat(secondChange).isFalse();
        assertThat(progress.asMap()).containsExactlyInAnyOrderEntriesOf(
                Map.of("exact", 1, "group", 1, "other", 0, "enemy", 0));
    }

    @Test
    void blockBreak_ShouldIgnoreDifferentBlockIdentities() {
        // Arrange
        List<Objective> objectives = List.of(
                new BlockObjective("stone", "Stone", BlockKey.minecraft("stone"), 2));
        var progress = tracker(objectives);

        // Act
        boolean changed = progress.registerBlockBreak(oak, objectives);

        // Assert
        assertThat(changed).isFalse();
        assertThat(progress.getProgress("stone")).isZero();
    }

    @Test
    void blockBreak_ShouldAdvanceExactTargetWithoutMatchingATag() {
        // Arrange
        var glass = new BlockSource(BlockKey.minecraft("glass"), false, false);
        List<Objective> objectives = List.of(
                new BlockObjective("exact", "Glass", glass.key(), 2),
                new BlockTagObjective("group", "Wood", new BlockTagKey("minecraft:logs"), 2));
        var progress = tracker(objectives);

        // Act
        boolean changed = progress.registerBlockBreak(glass, objectives);

        // Assert
        assertThat(changed).isTrue();
        assertThat(progress.asMap()).containsExactlyInAnyOrderEntriesOf(Map.of("exact", 1, "group", 0));
    }

    @ParameterizedTest
    @CsvSource({"world,0,0,1", "world,3,4,1", "world,5,0,1", "world,5.01,0,0", "nether,0,0,0"})
    void entityKill_ShouldUseEachObjectivesAreaIndependently(String world, double x, double z,
                                                            int scopedProgress) {
        // Arrange
        List<Objective> objectives = List.of(
                new EntityKillObjective("exact", "Zombie", zombie, 2, Optional.of(area)),
                new EntityKillObjective("group", "Goblin", EnemyKey.minecraft("zombie"), 2, Optional.of(area)),
                new EntityKillObjective("unrestricted", "Zombie", zombie, 2, Optional.empty()),
                new BlockObjective("block", "Stone", BlockKey.minecraft("stone"), 2));
        var progress = tracker(objectives);

        // Act
        boolean changed = progress.registerEntityKill(zombie,
                objectives, new WorldPosition(world, x, z));

        // Assert
        assertThat(changed).isTrue();
        assertThat(progress.asMap()).containsExactlyInAnyOrderEntriesOf(
                Map.of("exact", scopedProgress, "group", scopedProgress, "unrestricted", 1, "block", 0));
    }

    @Test
    void entityKill_ShouldAdvanceUnmappedExactEnemyAndIgnoreDifferentEnemy() {
        // Arrange
        EnemyKey bat = EnemyKey.minecraft("bat");
        List<Objective> objectives = List.of(
                new EntityKillObjective("bat", "Bat", bat, 2, Optional.empty()),
                new EntityKillObjective("zombie", "Zombie", zombie, 2, Optional.empty()));
        var progress = tracker(objectives);

        // Act
        boolean changed = progress.registerEntityKill(bat, objectives,
                new WorldPosition("world", 0, 0));

        // Assert
        assertThat(changed).isTrue();
        assertThat(progress.asMap()).containsExactlyInAnyOrderEntriesOf(Map.of("bat", 1, "zombie", 0));
    }

    @Test
    void structureDiscovery_ShouldAdvanceOnlyItsActionAndStopAtTheRequiredAmount() {
        // Arrange
        List<Objective> objectives = List.of(
                new StructureObjective("village", "Village", StructureType.VILLAGE, 1),
                new StructureObjective("city", "Ancient city", StructureType.ANCIENT_CITY, 1),
                new BlockObjective("block", "Stone", BlockKey.minecraft("stone"), 1),
                new EntityKillObjective("enemy", "Zombie", zombie, 1));
        var progress = tracker(objectives);

        // Act
        boolean firstChange = progress.registerStructureDiscovery(StructureType.VILLAGE, objectives);
        boolean secondChange = progress.registerStructureDiscovery(StructureType.VILLAGE, objectives);

        // Assert
        assertThat(firstChange).isTrue();
        assertThat(secondChange).isFalse();
        assertThat(progress.asMap()).containsExactlyInAnyOrderEntriesOf(
                Map.of("village", 1, "city", 0, "block", 0, "enemy", 0));
    }

    /** Creates the same initialized objective counters used by the progress service. */
    private QuestProgress tracker(List<Objective> objectives) {
        Map<String, Integer> counters = new HashMap<>();
        objectives.forEach(objective -> counters.put(objective.getKey(), 0));
        return new QuestProgress(counters, new HashMap<>());
    }
}
