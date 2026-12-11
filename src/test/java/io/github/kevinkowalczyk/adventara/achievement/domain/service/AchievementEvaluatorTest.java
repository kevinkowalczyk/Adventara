package io.github.kevinkowalczyk.adventara.achievement.domain.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.AchievementRank;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.QuestRequirements;
import io.github.kevinkowalczyk.adventara.achievement.infrastructure.registry.AchievementRegistry;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AchievementEvaluatorTest {

    @Nested
    class Evaluate {

        @Test
        void revisitsBlockedDependentsAndReusesTheirSourceMeasurement() {
            // Arrange
            var registry = new AchievementRegistry(Map.of(
                    "first", definition(3, Set.of()),
                    "second", definition(5, Set.of("first")),
                    "third", definition(8, Set.of())));
            var evaluator = new AchievementEvaluator(registry);
            var unlocked = new HashSet<String>();
            var transitions = new ArrayList<String>();
            var reads = new AtomicInteger();

            // Act
            evaluator.evaluate(List.of("second", "first", "third"), unlocked, key -> {
                reads.incrementAndGet();
                return 5;
            }, id -> {
                unlocked.add(id);
                transitions.add(id);
            });

            // Assert
            assertThat(transitions).containsExactly("first", "second");
            assertThat(reads.get()).isEqualTo(1);
        }

        @Test
        void neverReadsSourcesForStoredOrBlockedAchievements() {
            // Arrange
            var registry = new AchievementRegistry(Map.of(
                    "first", definition(3, Set.of()),
                    "second", definition(5, Set.of("missing"))));
            var evaluator = new AchievementEvaluator(registry);
            var unlocked = new HashSet<>(Set.of("first", "historical"));
            var transitions = new ArrayList<String>();

            // Act
            evaluator.evaluate(List.of("historical", "first", "second"), unlocked, key -> {
                throw new AssertionError("An ineligible source must not be read");
            }, transitions::add);

            // Assert
            assertThat(transitions).isEmpty();
            assertThat(unlocked).containsExactlyInAnyOrder("first", "historical");
        }
    }

    private static Achievement definition(int threshold, Set<String> prerequisites) {
        return new Achievement("Quests", "Complete quests", "Quests", AchievementRank.BRONZE,
                0, new QuestRequirements.Completed(threshold), prerequisites);
    }
}
