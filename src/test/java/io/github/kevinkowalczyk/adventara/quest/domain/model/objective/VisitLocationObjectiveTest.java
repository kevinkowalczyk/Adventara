package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldPosition;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class VisitLocationObjectiveTest {

    private static final QuestArea WATCHTOWER = new QuestArea(
            "world", 100, -50, 10, Optional.of("Old Watchtower"));

    @Nested
    class Construction {

        @Test
        void defaultsAmountToOne() {
            // Act
            VisitLocationObjective objective = new VisitLocationObjective(
                    ObjectiveKey.of("reach_watchtower"), "Scout the Old Watchtower", WATCHTOWER);

            // Assert
            assertThat(objective.getAmount()).isEqualTo(1);
            assertThat(objective.area()).isEqualTo(WATCHTOWER);
        }

        @ParameterizedTest
        @ValueSource(ints = {-1, 0, 2, 5})
        void rejectsAmountsOtherThanOne(int amount) {
            // Act / Assert
            assertThatThrownBy(() -> new VisitLocationObjective(
                    ObjectiveKey.of("reach_watchtower"), "Scout the Old Watchtower", WATCHTOWER, amount))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("1");
        }
    }

    @Nested
    class Matches {

        @ParameterizedTest
        @CsvSource({
                "world, 100, -50, true",
                "world, 110, -50, true",
                "world, 90, -50, true",
                "world, 100, -40, true",
                "world, 100, -60, true",
                "world, 106, -42, true",
                "world, 110.01, -50, false",
                "world, 89.99, -50, false",
                "world, 100, -39.99, false",
                "world, 108, -42, false",
                "world_nether, 100, -50, false"
        })
        void checksInclusiveHorizontalRadiusAndWorld(String world, double x, double z, boolean expected) {
            // Arrange
            VisitLocationObjective objective = new VisitLocationObjective(
                    ObjectiveKey.of("reach_watchtower"), "Scout the Old Watchtower", WATCHTOWER);

            // Act
            boolean matched = objective.matches(new WorldPosition(world, x, z));

            // Assert
            assertThat(matched).isEqualTo(expected);
        }

        @Test
        void returnsFalseWhenPositionIsNull() {
            // Arrange
            VisitLocationObjective objective = new VisitLocationObjective(
                    ObjectiveKey.of("reach_watchtower"), "Scout the Old Watchtower", WATCHTOWER);

            // Act / Assert
            assertThat(objective.matches(null)).isFalse();
        }
    }
}
