package de.htwsaar.stl.adventara.skills.loader;

import de.htwsaar.stl.adventara.skills.domain.progression.experience.ExperienceCurve;
import de.htwsaar.stl.adventara.skills.domain.progression.experience.ExponentialExperienceCurve;
import de.htwsaar.stl.adventara.skills.domain.progression.experience.LinearExperienceCurve;
import de.htwsaar.stl.adventara.skills.domain.progression.experience.UnsupportedExperienceCurveException;
import de.htwsaar.stl.adventara.skills.infrastructure.progression.experience.ExperienceCurveConfigLoader;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.*;

public class ExperienceCurveConfigLoaderTest {

    private final ExperienceCurveConfigLoader loader = new ExperienceCurveConfigLoader();

    @Test
    void load_shouldParseLinearCurve_fromValidYaml() {
        String yaml = """
                experienceCurve:
                  type: LINEAR
                  base: 100
                  increment: 50
                """;

        ExperienceCurve curve = loader.load(toStream(yaml));

        assertThat(curve).isInstanceOf(LinearExperienceCurve.class);
        assertThat(curve.xpRequiredForLevel(1)).isEqualTo(100);
        assertThat(curve.xpRequiredForLevel(2)).isEqualTo(150);
        assertThat(curve.xpRequiredForLevel(3)).isEqualTo(200);
    }

    @Test
    void load_shouldParseExponentialCurve_fromValidYaml() {
        String yaml = """
                experienceCurve:
                  type: EXPONENTIAL
                  base: 100
                  increment: 1.05
                """;

        ExperienceCurve curve = loader.load(toStream(yaml));

        assertThat(curve).isInstanceOf(ExponentialExperienceCurve.class);
        assertThat(curve.xpRequiredForLevel(1)).isEqualTo(100);
        assertThat(curve.xpRequiredForLevel(2)).isEqualTo(105);
        // 100 * 1.05^49, rounded
        assertThat(curve.xpRequiredForLevel(50)).isEqualTo(1092);
    }

    @Test
    void load_shouldThrow_whenTypeIsUnknown() {
        String yaml = """
                experienceCurve:
                  type: LOGARITHMIC
                  base: 100
                  increment: 50
                """;

        assertThatThrownBy(() -> loader.load(toStream(yaml)))
                .isInstanceOf(UnsupportedExperienceCurveException.class)
                .hasMessageContaining("LOGARITHMIC");
    }

    @Test
    void load_shouldThrow_whenTypeKeyIsMissing() {
        String yaml = """
                experienceCurve:
                  base: 100
                  increment: 50
                """;

        assertThatThrownBy(() -> loader.load(toStream(yaml)))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void load_shouldHandleIntegerIncrement_forExponentialCurve() {
        String yaml = """
            experienceCurve:
              type: EXPONENTIAL
              base: 100
              increment: 2
            """;

        ExperienceCurve curve = loader.load(toStream(yaml));

        assertThat(curve.xpRequiredForLevel(3)).isEqualTo(400); // 100 * 2^2
    }

    @Test
    void load_shouldThrow_whenBaseIsZeroOrNegative() {
        String yaml = """
            experienceCurve:
              type: LINEAR
              base: 0
              increment: 50
            """;

        assertThatThrownBy(() -> loader.load(toStream(yaml)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void load_shouldThrow_whenIncrementIsBelowZero() {
        String yaml = """
            experienceCurve:
              type: LINEAR
              base: 0
              increment: -1.0
            """;

        assertThatThrownBy(() -> loader.load(toStream(yaml)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void load_shouldNotThrow_whenIncrementIsZero() {
        String yaml = """
            experienceCurve:
              type: LINEAR
              base: 100
              increment: 0.0
            """;

        assertThatNoException().isThrownBy(() -> loader.load(toStream(yaml)));
    }

    private InputStream toStream(String yaml) {
        return new ByteArrayInputStream(yaml.getBytes(StandardCharsets.UTF_8));
    }
}
