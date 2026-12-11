package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.testsupport.TestQuestSourceCatalog;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser.EncounterParserYamlImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidatorImpl;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterFieldsRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterSpawnRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterWavesRule;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.EnemyKey;
import io.github.kevinkowalczyk.adventara.testsupport.EncounterConfigFixture;
import java.util.List;
import org.junit.jupiter.api.Test;

class EncounterMapperTest {
    @Test
    void apply_ShouldMapAValidatedExampleToTypedOrderedRecords() throws Exception {
        // Arrange
        var parser = new EncounterParserYamlImpl();
        var validator = new EncounterValidatorImpl(List.of(new EncounterFieldsRule(),
                new EncounterSpawnRule(), new EncounterWavesRule(TestQuestSourceCatalog.vanilla())));
        var mapper = new EncounterMapper();
        try (var input = getClass().getResourceAsStream("/encounter-parser-example.yml")) {
            var config = parser.parse(input);
            assertThat(validator.validateAll(List.of(config))).isEmpty();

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
    void apply_ShouldDetachImmutableDomainCollectionsFromMutableConfigs() {
        // Arrange
        var config = EncounterConfigFixture.valid();
        var mapper = new EncounterMapper();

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
