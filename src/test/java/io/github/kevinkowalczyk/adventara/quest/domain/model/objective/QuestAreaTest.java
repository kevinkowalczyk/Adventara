package io.github.kevinkowalczyk.adventara.quest.domain.model.objective;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.quest.domain.model.WorldPosition;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class QuestAreaTest {
    @ParameterizedTest
    @CsvSource({"NaN, 0", "Infinity, 0", "0, NaN", "0, -Infinity"})
    void construct_ShouldRejectNonFiniteCenters(double x, double z) {
        // Act / Assert
        assertThatThrownBy(() -> new QuestArea("world", x, z, 10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1, Double.NaN, Double.POSITIVE_INFINITY,
            Double.NEGATIVE_INFINITY})
    void construct_ShouldRejectInvalidRadii(double radius) {
        // Act / Assert
        assertThatThrownBy(() -> new QuestArea("world", 0, 0, radius))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " "})
    void construct_ShouldRejectBlankWorlds(String world) {
        // Act / Assert
        assertThatThrownBy(() -> new QuestArea(world, 0, 0, 10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @CsvSource({"world, 12, -3, true", "world, 15, 1, true", "world, 15, 1.01, false",
            "world, 17.01, -3, false", "world, 16, 1, false", "other, 12, -3, false"})
    void contains_ShouldCheckDistanceFromAnOffsetCenter(
            String world, double x, double z, boolean expected) {
        // Arrange
        var area = new QuestArea("world", 12, -3, 5);

        // Act
        boolean contained = area.contains(new WorldPosition(world, x, z));

        // Assert
        assertThat(contained).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "\t\n"})
    void construct_ShouldTreatBlankDisplayNamesAsAbsent(String displayName) {
        // Arrange / Act
        var area = new QuestArea("world", 0, 0, 10, Optional.of(displayName));

        // Assert
        assertThat(area.displayName()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"Oakwood Village", "  Oakwood Village  ", "\tOakwood Village\n"})
    void construct_ShouldRetainAndTrimNonblankDisplayNames(String displayName) {
        // Arrange / Act
        var area = new QuestArea("world", 0, 0, 10, Optional.of(displayName));

        // Assert
        assertThat(area.displayName()).contains("Oakwood Village");
    }

    @Test
    void construct_ShouldRejectMissingWorld() {
        // Act / Assert
        assertThatThrownBy(() -> new QuestArea(null, 0, 0, 10))
                .isInstanceOf(NullPointerException.class);
    }
}
