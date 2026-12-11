package io.github.kevinkowalczyk.adventara.skills.domain.experience;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExperienceTest {

    @Nested
    class Multiply {

        @Test
        void roundsOnlyBelowTheStoredPrecision() {
            // Arrange
            long oneXp = Experience.fromWholeXp(1);

            // Act
            long exactGain = Experience.multiply(oneXp, 1.2);
            long roundedGain = Experience.multiply(oneXp, 1.234);

            // Assert
            assertThat(exactGain).as("a 1.2 multiplier should preserve fractional XP exactly").isEqualTo(120L);
            assertThat(roundedGain).as("fractions below a hundredth should round half up").isEqualTo(123L);
        }
    }

    @Nested
    class Format {

        @Test
        void showsXpWithoutUnnecessaryDecimalPlaces() {
            // Arrange
            long fractionalUnits = 125;
            long wholeUnits = Experience.fromWholeXp(2);

            // Act
            String fractionalDisplay = Experience.format(fractionalUnits);
            String wholeDisplay = Experience.format(wholeUnits);

            // Assert
            assertThat(fractionalDisplay).as("hundredths should be visible to players").isEqualTo("1.25");
            assertThat(wholeDisplay).as("whole XP should not show trailing zeroes").isEqualTo("2");
        }
    }
}
