package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionParseException;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.FormerFormatException;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EncounterParserTest {
    private final EncounterParserYamlImpl parser = new EncounterParserYamlImpl();

    @Nested
    class Parse {

        @Test
        void readsWavesAndHyphenatedFields() throws Exception {
            // Arrange
            try (var input = getClass().getResourceAsStream("/encounter-parser-example.yml")) {
                // Act
                EncounterConfig config = parser.parse(input);

                // Assert
                assertThat(config.getId()).isEqualTo("farmer_rescue");
                assertThat(config.getSpawn().getArea()).isEqualTo("farmer_field");
                assertThat(config.getSpawn().getRadius()).isEqualTo(18.0);
                assertThat(config.getTimeoutSeconds()).isEqualTo(300);
                assertThat(config.getWaves()).hasSize(2);
                assertThat(config.getWaves().getFirst().getDelaySeconds()).isNull();
                assertThat(config.getWaves().getFirst().getEnemies().getFirst().getTarget())
                        .isEqualTo("minecraft:zombie");
                assertThat(config.getWaves().get(1).getDelaySeconds()).isEqualTo(5);
                assertThat(config.getWaves().get(1).getEnemies().getFirst().getAmount()).isEqualTo(4);
            }
        }

        @Test
        void keepsUnknownTargetsAndMissingNumbersForValidation() {
            // Arrange
            var input = yaml("""
                    id: incomplete
                    spawn: {}
                    waves:
                      - enemies:
                          - target: MAGIC
                    """);

            // Act
            EncounterConfig config = parser.parse(input);

            // Assert
            assertThat(config.getSpawn().getArea()).isNull();
            assertThat(config.getSpawn().getRadius()).isNull();
            assertThat(config.getTimeoutSeconds()).isNull();
            assertThat(config.getWaves().getFirst().getEnemies().getFirst().getTarget())
                    .isEqualTo("minecraft:MAGIC");
            assertThat(config.getWaves().getFirst().getEnemies().getFirst().getAmount()).isNull();
        }

        @Test
        void readsIndependentDefinitionsAfterAParsingFailure() {
            // Arrange
            var malformedInput = yaml("id: [broken");
            var firstInput = yaml("id: first\ntimeout-seconds: 180");
            var secondInput = yaml("id: second");

            // Act
            Throwable thrown = catchThrowable(() -> parser.parse(malformedInput));
            EncounterConfig first = parser.parse(firstInput);
            EncounterConfig second = parser.parse(secondInput);

            // Assert
            assertThat(thrown).isInstanceOf(DefinitionParseException.class);
            assertThat(first.getId()).isEqualTo("first");
            assertThat(first.getTimeoutSeconds()).isEqualTo(180);
            assertThat(second.getId()).isEqualTo("second");
            assertThat(second.getTimeoutSeconds()).isNull();
        }
    }

    @Nested
    class RejectMalformedInput {

        @ParameterizedTest
        @ValueSource(strings = {
                "id: [broken", "id: first\nid: second", "spawn: text",
                "spawn:\n  y: 64", "id: first\n---\nid: second",
                "timeout-seconds: 1.5", "timeout-seconds: 4294967297",
                "timeout-seconds: '180'", "waves:\n  - delay-seconds: 1.5",
                "waves:\n  - enemies:\n      - amount: 4294967297"
        })
        void rejectsMalformedShapesDuplicateKeysAndInvalidIntegers(String content) {
            // Arrange
            var input = yaml(content);

            // Act
            Throwable thrown = catchThrowable(() -> parser.parse(input));

            // Assert
            assertThat(thrown).isInstanceOf(DefinitionParseException.class).hasCauseInstanceOf(
                    RuntimeException.class);
        }
    }

    @Nested
    class OldFormat {

        @ParameterizedTest
        @ValueSource(strings = {
                "id: old\nspawn:\n  world: world\n  center:\n    x: 0\n    z: 0\n  radius: 5",
                "id: old\nspawn:\n  radius: 5\n  center: {x: 0, z: 0}",
                "id: old\nspawn: {world: world, radius: 5}"
        })
        void namesTheMigrationSectionForASpawnWithWorldOrCenter(String content) {
            // Act
            Throwable thrown = catchThrowable(() -> parser.parse(yaml(content)));

            // Assert
            assertThat(thrown).isInstanceOf(FormerFormatException.class)
                    .hasMessageStartingWith("uses the old encounter format")
                    .hasMessageContaining("docs/quests/definition.md")
                    .hasCauseInstanceOf(DefinitionParseException.class);
        }

        @Test
        void keepsTheNormalMessageForOtherMistakes() {
            // Act
            Throwable thrown = catchThrowable(() -> parser.parse(yaml("id: typo\nwavez: []")));

            // Assert
            assertThat(thrown).hasMessageStartingWith("Could not parse encounter").hasMessageContaining("wavez");
        }
    }

    private ByteArrayInputStream yaml(String value) {
        return new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8));
    }
}
