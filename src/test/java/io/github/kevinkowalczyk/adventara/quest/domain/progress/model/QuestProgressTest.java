package io.github.kevinkowalczyk.adventara.quest.domain.progress.model;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EncounterObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class QuestProgressTest {

    private final EntityKillObjective objective =
            new EntityKillObjective(ObjectiveKey.of("kill"), "Goblins", EnemyKey.minecraft("zombie"), 5);

    @Nested
    class RegisterEntityKill {

        @Test
        void reportsAnUnrestrictedProgressChange() {
            // Arrange
            var progress = tracker(0);

            // Act
            boolean changed = progress.registerEntityKill(
                    EnemyKey.minecraft("zombie"), List.of(objective), new WorldPosition("world", 0, 0));

            // Assert
            assertThat(changed).isTrue();
            assertThat(progress.getProgress(ObjectiveKey.of("kill"))).isEqualTo(1);
        }
    }

    @Nested
    class RegisterEncounterCompletion {

        private final EncounterObjective win =
                new EncounterObjective(ObjectiveKey.of("win"), "Win", EncounterId.of("morwens_end"));

        @Test
        void advancesMatchingObjectiveOnceAndIgnoresUnrelatedEncounters() {
            // Arrange
            var progress = new QuestProgress(new HashMap<>(Map.of(ObjectiveKey.of("win"), 0)), new HashMap<>());

            // Act
            boolean unrelated = progress.registerEncounterCompletion(EncounterId.of("other"), List.of(win));
            boolean matched = progress.registerEncounterCompletion(EncounterId.of("morwens_end"), List.of(win));
            boolean repeated = progress.registerEncounterCompletion(EncounterId.of("morwens_end"), List.of(win));

            // Assert
            assertThat(unrelated).isFalse();
            assertThat(matched).isTrue();
            assertThat(repeated).isFalse();
            assertThat(progress.getProgress(ObjectiveKey.of("win"))).isEqualTo(1);
        }
    }

    @Nested
    class RegisterItemCraft {

        private final ItemKey pickaxe = new ItemKey("minecraft:iron_pickaxe");
        private final CraftItemObjective craft =
                new CraftItemObjective(ObjectiveKey.of("craft"), "Craft pickaxes", pickaxe, 3);

        @Test
        void accumulatesPartialBatchesAndCapsAtRequiredAmount() {
            // Arrange
            var progress = new QuestProgress(new HashMap<>(), new HashMap<>());

            // Act
            boolean partial = progress.registerItemCraft(pickaxe, 2, List.of(craft));
            boolean overflow = progress.registerItemCraft(pickaxe, 4, List.of(craft));
            boolean alreadyDone = progress.registerItemCraft(pickaxe, 1, List.of(craft));

            // Assert
            assertThat(partial).isTrue();
            assertThat(overflow).isTrue();
            assertThat(alreadyDone).isFalse();
            assertThat(progress.getProgress(ObjectiveKey.of("craft"))).isEqualTo(3);
        }

        @Test
        void ignoresUnrelatedItemsAndNonPositiveAmounts() {
            // Arrange
            var progress = new QuestProgress(new HashMap<>(), new HashMap<>());

            // Act
            boolean unrelated = progress.registerItemCraft(new ItemKey("minecraft:oak_planks"), 4, List.of(craft));
            boolean zero = progress.registerItemCraft(pickaxe, 0, List.of(craft));
            boolean negative = progress.registerItemCraft(pickaxe, -1, List.of(craft));

            // Assert
            assertThat(unrelated).isFalse();
            assertThat(zero).isFalse();
            assertThat(negative).isFalse();
            assertThat(progress.getProgress(ObjectiveKey.of("craft"))).isZero();
        }
    }

    @Nested
    class IncreaseProgress {

        @ParameterizedTest
        @ValueSource(ints = {0, -1})
        void ignoresNonPositiveAmounts(int amount) {
            // Arrange
            var progress = tracker(0);

            // Act
            boolean changed = progress.increaseProgress(objective, amount);

            // Assert
            assertThat(changed).isFalse();
            assertThat(progress.getProgress(ObjectiveKey.of("kill"))).isZero();
        }

        @Test
        void countsAnObjectiveMissingFromTheMapFromZero() {
            // Arrange
            var progress = new QuestProgress(new HashMap<>(), new HashMap<>());

            // Act
            boolean changed = progress.increaseProgress(objective, 2);

            // Assert
            assertThat(changed).isTrue();
            assertThat(progress.getProgress(ObjectiveKey.of("kill"))).isEqualTo(2);
        }

        @Test
        void keepsCompletedObjectivesUnchanged() {
            // Arrange
            var progress = tracker(5);

            // Act
            boolean changed = progress.increaseProgress(objective, 1);

            // Assert
            assertThat(changed).isFalse();
            assertThat(progress.getProgress(ObjectiveKey.of("kill"))).isEqualTo(5);
        }
    }

    @Nested
    class UpdateMilestone {

        @Test
        void doesNotStoreAnUnreachedMilestone() {
            // Arrange
            var progress = tracker(0);

            // Act
            progress.updateMilestone(ObjectiveKey.of("kill"), QuestProgressMileStone.NONE);

            // Assert
            assertThat(progress.snapshot().milestones()).isEmpty();
            assertThat(progress.getMilestone(ObjectiveKey.of("kill"))).isEqualTo(QuestProgressMileStone.NONE);
        }
    }

    private QuestProgress tracker(int current) {
        return new QuestProgress(new HashMap<>(Map.of(ObjectiveKey.of("kill"), current)), new HashMap<>());
    }
}
