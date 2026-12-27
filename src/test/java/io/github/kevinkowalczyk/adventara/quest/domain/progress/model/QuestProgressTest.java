package io.github.kevinkowalczyk.adventara.quest.domain.progress.model;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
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
