package de.htwsaar.stl.adventara.encounters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import de.htwsaar.stl.adventara.encounters.infrastructure.config.EncounterConfig;
import de.htwsaar.stl.adventara.encounters.infrastructure.exception.EncounterParseException;
import de.htwsaar.stl.adventara.encounters.infrastructure.parser.EncounterParserYamlImpl;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EncounterParserTest {
    private final EncounterParserYamlImpl parser = new EncounterParserYamlImpl();

    @Test
    void parse_ShouldReadTheBundledWavesAndHyphenatedFields() throws Exception {
        // Arrange
        try (var input = getClass().getResourceAsStream("/encounters/farmer_rescue.yml")) {
            // Act
            EncounterConfig config = parser.parse(input);

            // Assert
            assertThat(config.getId()).isEqualTo("farmer_rescue");
            assertThat(config.getSpawn().getCenter().getX()).isEqualTo(300.0);
            assertThat(config.getSpawn().getCenter().getZ()).isEqualTo(-180.0);
            assertThat(config.getSpawn().getRadius()).isEqualTo(18.0);
            assertThat(config.getTimeoutSeconds()).isEqualTo(300);
            assertThat(config.getWaves()).hasSize(2);
            assertThat(config.getWaves().getFirst().getDelaySeconds()).isNull();
            assertThat(config.getWaves().getFirst().getEnemies().getFirst().getTarget())
                    .isEqualTo("minecraft:pillager");
            assertThat(config.getWaves().get(1).getDelaySeconds()).isEqualTo(5);
            assertThat(config.getWaves().get(1).getEnemies().getFirst().getAmount()).isEqualTo(6);
        }
    }

    @Test
    void parse_ShouldKeepUnknownTargetsAndMissingNumbersForValidation() {
        // Arrange
        var input = yaml("""
                id: incomplete
                spawn:
                  center:
                    x: 0
                waves:
                  - enemies:
                      - target: MAGIC
                """);

        // Act
        EncounterConfig config = parser.parse(input);

        // Assert
        assertThat(config.getSpawn().getCenter().getX()).isZero();
        assertThat(config.getSpawn().getCenter().getZ()).isNull();
        assertThat(config.getSpawn().getRadius()).isNull();
        assertThat(config.getTimeoutSeconds()).isNull();
        assertThat(config.getWaves().getFirst().getEnemies().getFirst().getTarget())
                .isEqualTo("MAGIC");
        assertThat(config.getWaves().getFirst().getEnemies().getFirst().getAmount()).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "id: [broken", "id: first\nid: second", "spawn: text",
            "spawn:\n  center:\n    y: 64", "id: first\n---\nid: second",
            "timeout-seconds: 1.5", "timeout-seconds: 4294967297",
            "timeout-seconds: '180'", "waves:\n  - delay-seconds: 1.5",
            "waves:\n  - enemies:\n      - amount: 4294967297"
    })
    void parse_ShouldRejectMalformedShapesDuplicateKeysAndInvalidIntegers(String content) {
        // Arrange
        var input = yaml(content);

        // Act
        Throwable thrown = catchThrowable(() -> parser.parse(input));

        // Assert
        assertThat(thrown).isInstanceOf(EncounterParseException.class).hasCauseInstanceOf(
                RuntimeException.class);
    }

    @Test
    void parse_ShouldReadIndependentDefinitionsAfterAParsingFailure() {
        // Arrange
        var malformedInput = yaml("id: [broken");
        var firstInput = yaml("id: first\ntimeout-seconds: 180");
        var secondInput = yaml("id: second");

        // Act
        Throwable thrown = catchThrowable(() -> parser.parse(malformedInput));
        EncounterConfig first = parser.parse(firstInput);
        EncounterConfig second = parser.parse(secondInput);

        // Assert
        assertThat(thrown).isInstanceOf(EncounterParseException.class);
        assertThat(first.getId()).isEqualTo("first");
        assertThat(first.getTimeoutSeconds()).isEqualTo(180);
        assertThat(second.getId()).isEqualTo("second");
        assertThat(second.getTimeoutSeconds()).isNull();
    }

    private ByteArrayInputStream yaml(String value) {
        return new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8));
    }
}
