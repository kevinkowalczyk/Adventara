package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.mapper;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterCenter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterSpawn;
import io.github.kevinkowalczyk.adventara.testsupport.TestAreas;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.testsupport.TestGameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser.EncounterParserYamlImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidator;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterFieldsRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterSpawnRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterWavesRule;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.testsupport.EncounterConfigFixture;
import java.util.List;
import org.junit.jupiter.api.Test;

class EncounterMapperTest {
    @Test
    void mapsAValidatedExampleToTypedOrderedRecords() throws Exception {
        // Arrange
        var parser = new EncounterParserYamlImpl();
        var validator = new EncounterValidator(List.of(new EncounterFieldsRule(),
                new EncounterSpawnRule(), new EncounterWavesRule(TestGameplaySourceCatalog.vanilla())));
        var areas = TestAreas.catalog();
        var mapper = new EncounterMapper(areas);
        try (var input = getClass().getResourceAsStream("/encounter-parser-example.yml")) {
            var config = parser.parse(input);
            assertThat(validator.validateAll(List.of(config), areas.ids()).lines()).isEmpty();

            // Act
            var encounter = mapper.apply(config);

            // Assert
            assertThat(encounter.id()).isEqualTo(EncounterId.of("farmer_rescue"));
            assertThat(encounter.spawn().center().x()).isEqualTo(122.0);
            assertThat(encounter.spawn().center().z()).isEqualTo(-340.0);
            assertThat(encounter.spawn().world()).isEqualTo("world");
            assertThat(encounter.spawn().radius()).isEqualTo(18.0);
            assertThat(encounter.timeoutSeconds()).isEqualTo(300);
            assertThat(encounter.waves()).extracting(wave -> wave.delaySeconds())
                    .containsExactly(0, 5);
            assertThat(encounter.waves().getFirst().enemies().getFirst().target())
                    .isEqualTo(EnemyKey.minecraft("zombie"));
            assertThat(encounter.waves().get(1).enemies().getFirst().target())
                    .isEqualTo(EnemyKey.minecraft("skeleton"));
        }
    }

    @Test
    void takesWorldCenterAndAMissingRadiusFromTheArea() {
        // Arrange
        var config = EncounterConfigFixture.valid();
        config.getSpawn().setRadius(null);
        var mapper = new EncounterMapper(TestAreas.catalog());

        // Act
        var spawn = mapper.apply(config).spawn();

        // Assert
        assertThat(spawn).isEqualTo(new EncounterSpawn("world", new EncounterCenter(122, -340), 18));
    }

    @Test
    void anOwnRadiusReplacesTheOneOfTheArea() {
        // Arrange
        var mapper = new EncounterMapper(TestAreas.catalog());

        // Act
        var spawn = mapper.apply(EncounterConfigFixture.valid()).spawn();

        // Assert
        assertThat(spawn).isEqualTo(new EncounterSpawn("world", new EncounterCenter(122, -340), 20));
    }

    @Test
    void detachesImmutableDomainCollectionsFromMutableConfigs() {
        // Arrange
        var config = EncounterConfigFixture.valid();
        var mapper = new EncounterMapper(TestAreas.catalog());

        // Act
        var encounter = mapper.apply(config);
        config.getWaves().getFirst().getEnemies().getFirst().setAmount(99);
        config.setWaves(List.of());
        Throwable mutation = catchThrowable(() -> encounter.waves().clear());
        Throwable enemyMutation = catchThrowable(() ->
                encounter.waves().getFirst().enemies().clear());

        // Assert
        assertThat(encounter.waves()).hasSize(1);
        assertThat(encounter.waves().getFirst().enemies().getFirst().amount()).isEqualTo(8);
        assertThat(mutation).isInstanceOf(UnsupportedOperationException.class);
        assertThat(enemyMutation).isInstanceOf(UnsupportedOperationException.class);
    }
}
