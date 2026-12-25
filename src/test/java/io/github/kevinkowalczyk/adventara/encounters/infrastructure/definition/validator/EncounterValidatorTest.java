package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.TestGameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EnemyConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterFieldsRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterSpawnRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterWavesRule;
import io.github.kevinkowalczyk.adventara.testsupport.EncounterConfigFixture;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EncounterValidatorTest {
    private final EncounterValidatorImpl validator = new EncounterValidatorImpl(List.of(
            new EncounterFieldsRule(), new EncounterSpawnRule(), new EncounterWavesRule(TestGameplaySourceCatalog.vanilla())));

    @Nested
    class Accepts {

        @Test
        void validSurfaceSpawnWithoutAWorldLookup() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.getSpawn().setWorld("not_loaded_yet");

            // Act
            var errors = validator.validateAll(List.of(config));

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void zeroCoordinatesAndAnExplicitZeroDelay() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.getSpawn().getCenter().setX(0.0);
            config.getSpawn().getCenter().setZ(0.0);
            config.getWaves().getFirst().setDelaySeconds(0);

            // Act
            var errors = validator.validateAll(List.of(config));

            // Assert
            assertThat(errors).isEmpty();
        }
    }

    @Nested
    class Rejects {

        @Test
        void missingFieldsWithEncounterIdAndFieldPaths() {
            // Arrange
            var config = new EncounterConfig();
            config.setId("broken");

            // Act
            var errors = validator.validateAll(List.of(config));

            // Assert
            assertThat(errors).extracting(error -> error.encounterId()).containsOnly("broken");
            assertThat(errors).extracting(error -> error.field())
                    .contains("spawn", "waves", "timeout-seconds");
        }

        @Test
        void duplicateIdsAndNullDefinitions() {
            // Arrange
            var configs = Arrays.asList(EncounterConfigFixture.valid(),
                    EncounterConfigFixture.valid(), null);

            // Act
            var errors = validator.validateAll(configs);

            // Assert
            assertThat(errors).extracting(error -> error.message())
                    .contains("duplicate encounter id: farmer_rescue", "definition must not be null");
        }

        @ParameterizedTest
        @ValueSource(strings = {"GOBLIN", "minecraft:missing_enemy", "minecraft:player",
                "minecraft:arrow", "minecraft:stone", "Minecraft:zombie", " "})
        void unknownOrNonEntityTargets(String target) {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.getWaves().getFirst().getEnemies().getFirst().setTarget(target);

            // Act
            var errors = validator.validateAll(List.of(config));

            // Assert
            assertThat(errors).extracting(error -> error.field())
                    .containsExactly("waves[1].enemies[1].target");
        }

        @Test
        void nonFiniteAndMissingCoordinates() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.getSpawn().getCenter().setX(Double.NaN);
            config.getSpawn().getCenter().setZ(null);
            config.getSpawn().setRadius(Double.POSITIVE_INFINITY);

            // Act
            var errors = validator.validateAll(List.of(config));

            // Assert
            assertThat(errors).extracting(error -> error.field())
                    .containsExactly("spawn.center.x", "spawn.center.z", "spawn.radius");
        }

        @Test
        void invalidCountsDurationsAndBlankWorld() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.setTimeoutSeconds(0);
            config.getSpawn().setWorld(" ");
            config.getSpawn().setRadius(0.0);
            config.getWaves().getFirst().setDelaySeconds(-1);
            config.getWaves().getFirst().getEnemies().getFirst().setAmount(0);

            // Act
            var errors = validator.validateAll(List.of(config));

            // Assert
            assertThat(errors).extracting(error -> error.field()).contains(
                    "timeout-seconds", "spawn.world", "spawn.radius",
                    "waves[1].delay-seconds", "waves[1].enemies[1].amount");
        }

        @Test
        void nullAndEmptyWaveContents() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.getWaves().getFirst().setEnemies(Arrays.asList((EnemyConfig) null));
            config.setWaves(Arrays.asList(config.getWaves().getFirst(), null));

            // Act
            var errors = validator.validateAll(List.of(config));

            // Assert
            assertThat(errors).extracting(error -> error.field())
                    .containsExactly("waves[1].enemies[1]", "waves[2]");
        }

        @Test
        void emptyWavesAndEmptyEnemyGroups() {
            // Arrange
            var noWaves = EncounterConfigFixture.valid();
            noWaves.setWaves(List.of());
            var noEnemies = EncounterConfigFixture.valid();
            noEnemies.setId("empty_wave");
            noEnemies.getWaves().getFirst().setEnemies(List.of());

            // Act
            var errors = validator.validateAll(List.of(noWaves, noEnemies));

            // Assert
            assertThat(errors).extracting(error -> error.field())
                    .containsExactly("waves", "waves[1].enemies");
        }

        @Test
        void missingIdentityCenterAndEnemyFieldsTogether() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.setId(" ");
            config.getSpawn().setCenter(null);
            config.getWaves().getFirst().setEnemies(List.of(new EnemyConfig()));

            // Act
            var errors = validator.validateAll(List.of(config));

            // Assert
            assertThat(errors).extracting(error -> error.field()).containsExactly(
                    "id", "spawn.center", "waves[1].enemies[1].target", "waves[1].enemies[1].amount");
        }
    }
}
