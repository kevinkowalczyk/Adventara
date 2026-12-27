package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator;

import java.util.Set;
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
    private static final Set<String> AREAS = Set.of("farmer_field");

    private final EncounterValidator validator = new EncounterValidator(List.of(
            new EncounterFieldsRule(), new EncounterSpawnRule(), new EncounterWavesRule(TestGameplaySourceCatalog.vanilla())));

    @Nested
    class Accepts {

        @Test
        void anAreaWithoutItsOwnRadius() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.getSpawn().setRadius(null);

            // Act
            var errors = validator.validateAll(List.of(config), AREAS).lines();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void anExplicitZeroDelay() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.getWaves().getFirst().setDelaySeconds(0);

            // Act
            var errors = validator.validateAll(List.of(config), AREAS).lines();

            // Assert
            assertThat(errors).isEmpty();
        }

        @Test
        void aTargetWithoutNamespace() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.getWaves().getFirst().getEnemies().getFirst().setTarget("zombie");

            // Act
            var errors = validator.validateAll(List.of(config), AREAS).lines();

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
            var errors = validator.validateAll(List.of(config), AREAS).lines();

            // Assert
            assertThat(errors).containsExactlyInAnyOrder(
                    "broken: 'spawn' is required",
                    "broken: 'waves' must not be empty",
                    "broken: 'timeout-seconds' is required");
        }

        @Test
        void duplicateIds() {
            // Arrange
            var configs = List.of(EncounterConfigFixture.valid(), EncounterConfigFixture.valid());

            // Act
            var errors = validator.validateAll(configs, AREAS).lines();

            // Assert
            assertThat(errors).containsExactly("farmer_rescue: 'id' is used by more than one encounter");
        }

        @ParameterizedTest
        @ValueSource(strings = {"GOBLIN", "minecraft:missing_enemy", "minecraft:player",
                "minecraft:arrow", "minecraft:stone", "Minecraft:zombie", " "})
        void unknownOrNonEntityTargets(String target) {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.getWaves().getFirst().getEnemies().getFirst().setTarget(target);

            // Act
            var errors = validator.validateAll(List.of(config), AREAS).lines();

            // Assert
            assertThat(errors).extracting(EncounterValidatorTest::path)
                    .containsExactly("waves[1].enemies[1].target");
        }

        @Test
        void nonFiniteSpawnRadius() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.getSpawn().setRadius(Double.POSITIVE_INFINITY);

            // Act
            var errors = validator.validateAll(List.of(config), AREAS).lines();

            // Assert
            assertThat(errors).extracting(EncounterValidatorTest::path).containsExactly("spawn.radius");
        }

        @Test
        void unknownArea() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.getSpawn().setArea("nowhere");

            // Act
            var errors = validator.validateAll(List.of(config), AREAS).lines();

            // Assert
            assertThat(errors).containsExactly("farmer_rescue: 'spawn.area' does not exist: nowhere");
        }

        @Test
        void invalidCountsDurationsAndBlankArea() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.setTimeoutSeconds(0);
            config.getSpawn().setArea(" ");
            config.getSpawn().setRadius(0.0);
            config.getWaves().getFirst().setDelaySeconds(-1);
            config.getWaves().getFirst().getEnemies().getFirst().setAmount(0);

            // Act
            var errors = validator.validateAll(List.of(config), AREAS).lines();

            // Assert
            assertThat(errors).extracting(EncounterValidatorTest::path).contains(
                    "timeout-seconds", "spawn.area", "spawn.radius",
                    "waves[1].delay-seconds", "waves[1].enemies[1].amount");
        }

        @Test
        void nullAndEmptyWaveContents() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.getWaves().getFirst().setEnemies(Arrays.asList((EnemyConfig) null));
            config.setWaves(Arrays.asList(config.getWaves().getFirst(), null));

            // Act
            var errors = validator.validateAll(List.of(config), AREAS).lines();

            // Assert
            assertThat(errors).extracting(EncounterValidatorTest::path)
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
            var errors = validator.validateAll(List.of(noWaves, noEnemies), AREAS).lines();

            // Assert
            assertThat(errors).extracting(EncounterValidatorTest::path)
                    .containsExactly("waves", "waves[1].enemies");
        }

        @Test
        void missingIdentityAreaAndEnemyFieldsTogether() {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.setId(" ");
            config.getSpawn().setArea(null);
            config.getWaves().getFirst().setEnemies(List.of(new EnemyConfig()));

            // Act
            var errors = validator.validateAll(List.of(config), AREAS).lines();

            // Assert
            assertThat(errors).extracting(EncounterValidatorTest::path).containsExactly(
                    "id", "spawn.area", "waves[1].enemies[1].target", "waves[1].enemies[1].amount");
        }
    }

    /** The quoted path of a problem line. */
    private static String path(String problem) {
        return problem.substring(problem.indexOf('\'') + 1, problem.lastIndexOf('\''));
    }
}
