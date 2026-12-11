package io.github.kevinkowalczyk.adventara.skills.infrastructure.definition;

import io.github.kevinkowalczyk.adventara.skills.domain.progression.experience.ExperienceCurve;
import io.github.kevinkowalczyk.adventara.skills.domain.progression.experience.ExponentialExperienceCurve;
import io.github.kevinkowalczyk.adventara.skills.domain.progression.experience.LinearExperienceCurve;
import io.github.kevinkowalczyk.adventara.skills.domain.progression.experience.UnsupportedExperienceCurveException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.*;

public class ExperienceCurveConfigLoaderTest {

    private final ExperienceCurveConfigLoader loader = new ExperienceCurveConfigLoader();

    @Nested
    class ValidCurves {

        @Test
        void parsesALinearCurveFromValidYaml() {
            // Arrange
            String yaml = """
                    experienceCurve:
                      type: LINEAR
                      base: 100
                      increment: 50
                    """;

            // Act
            ExperienceCurve curve = loader.load(toStream(yaml));

            // Assert
            assertThat(curve).isInstanceOf(LinearExperienceCurve.class);
            assertThat(curve.xpRequiredForLevel(1)).as("level one should require 100 XP in units").isEqualTo(10_000L);
            assertThat(curve.xpRequiredForLevel(2)).as("level two should require 150 XP in units").isEqualTo(15_000L);
            assertThat(curve.xpRequiredForLevel(3)).as("level three should require 200 XP in units").isEqualTo(20_000L);
        }

        @Test
        void parsesAnExponentialCurveFromValidYaml() {
            // Arrange
            String yaml = """
                    experienceCurve:
                      type: EXPONENTIAL
                      base: 100
                      increment: 1.05
                    """;

            // Act
            ExperienceCurve curve = loader.load(toStream(yaml));

            // Assert
            assertThat(curve).isInstanceOf(ExponentialExperienceCurve.class);
            assertThat(curve.xpRequiredForLevel(1)).as("the base requirement should be scaled").isEqualTo(10_000L);
            assertThat(curve.xpRequiredForLevel(2)).as("the second requirement should be scaled").isEqualTo(10_500L);
            // 100 * 1.05^49, rounded
            assertThat(curve.xpRequiredForLevel(50)).as("higher requirements should retain the same curve").isEqualTo(109_200L);
        }

        @Test
        void handlesAnIntegerIncrementForAnExponentialCurve() {
            // Arrange
            String yaml = """
                    experienceCurve:
                      type: EXPONENTIAL
                      base: 100
                      increment: 2
                    """;

            // Act
            ExperienceCurve curve = loader.load(toStream(yaml));

            // Assert
            assertThat(curve.xpRequiredForLevel(3)).isEqualTo(40_000L); // 100 * 2^2 XP
        }

        @Test
        void acceptsAZeroIncrement() {
            // Arrange
            String yaml = """
                    experienceCurve:
                      type: LINEAR
                      base: 100
                      increment: 0.0
                    """;

            // Act & Assert
            assertThatNoException().isThrownBy(() -> loader.load(toStream(yaml)));
        }
    }

    @Nested
    class InvalidCurves {

        @Test
        void throwsWhenTypeIsUnknown() {
            // Arrange
            String yaml = """
                    experienceCurve:
                      type: LOGARITHMIC
                      base: 100
                      increment: 50
                    """;

            // Act & Assert
            assertThatThrownBy(() -> loader.load(toStream(yaml)))
                    .isInstanceOf(UnsupportedExperienceCurveException.class)
                    .hasMessageContaining("LOGARITHMIC");
        }

        @Test
        void throwsWhenTypeKeyIsMissing() {
            // Arrange
            String yaml = """
                    experienceCurve:
                      base: 100
                      increment: 50
                    """;

            // Act & Assert
            assertThatThrownBy(() -> loader.load(toStream(yaml)))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        void throwsWhenBaseIsZeroOrNegative() {
            // Arrange
            String yaml = """
                    experienceCurve:
                      type: LINEAR
                      base: 0
                      increment: 50
                    """;

            // Act & Assert
            assertThatThrownBy(() -> loader.load(toStream(yaml)))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void throwsWhenIncrementIsBelowZero() {
            // Arrange
            String yaml = """
                    experienceCurve:
                      type: LINEAR
                      base: 0
                      increment: -1.0
                    """;

            // Act & Assert
            assertThatThrownBy(() -> loader.load(toStream(yaml)))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    private InputStream toStream(String yaml) {
        return new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8));
    }
}
