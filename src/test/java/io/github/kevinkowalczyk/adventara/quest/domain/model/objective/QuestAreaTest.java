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

class QuestAreaTest {

    @Nested
    class Construct {

        @ParameterizedTest
        @CsvSource({"NaN, 0", "Infinity, 0", "0, NaN", "0, -Infinity"})
        void rejectsNonFiniteCenters(double x, double z) {
            // Act & Assert
            assertThatThrownBy(() -> new QuestArea("world", x, z, 10))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @ParameterizedTest
        @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY,
                Double.NEGATIVE_INFINITY})
        void rejectsInvalidRadii(double radius) {
            // Act & Assert
            assertThatThrownBy(() -> new QuestArea("world", 0, 0, radius))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " "})
        void rejectsBlankWorlds(String world) {
            // Act & Assert
            assertThatThrownBy(() -> new QuestArea(world, 0, 0, 10))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void rejectsMissingWorld() {
            // Act & Assert
            assertThatThrownBy(() -> new QuestArea(null, 0, 0, 10))
                    .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class DisplayName {

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "\t\n"})
        void treatsBlankNamesAsAbsent(String displayName) {
            // Act
            var area = new QuestArea("world", 0, 0, 10, Optional.of(displayName));

            // Assert
            assertThat(area.displayName()).isEmpty();
        }

        @ParameterizedTest
        @ValueSource(strings = {"Oakwood Village", "  Oakwood Village  ", "\tOakwood Village\n"})
        void retainsAndTrimsNonblankNames(String displayName) {
            // Act
            var area = new QuestArea("world", 0, 0, 10, Optional.of(displayName));

            // Assert
            assertThat(area.displayName()).contains("Oakwood Village");
        }
    }

    @Nested
    class Contains {

        @ParameterizedTest
        @CsvSource({"world, 12, -3, true", "world, 15, 1, true", "world, 15, 1.01, false",
                "world, 17.01, -3, false", "world, 16, 1, false", "other, 12, -3, false"})
        void checksDistanceFromAnOffsetCenter(String world, double x, double z, boolean expected) {
            // Arrange
            var area = new QuestArea("world", 12, -3, 5);

            // Act
            boolean contained = area.contains(new WorldPosition(world, x, z));

            // Assert
            assertThat(contained).isEqualTo(expected);
        }
    }
}
