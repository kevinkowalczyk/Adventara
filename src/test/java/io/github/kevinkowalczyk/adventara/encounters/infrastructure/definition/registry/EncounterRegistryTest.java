package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area.AreaCatalog;
import io.github.kevinkowalczyk.adventara.testsupport.TestAreas;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.InvalidDefinitionException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.testsupport.TestGameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.encounters.domain.exception.EncounterException;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.loader.EncounterLoader;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.mapper.EncounterMapper;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidator;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterFieldsRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterSpawnRule;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterWavesRule;
import io.github.kevinkowalczyk.adventara.testsupport.EncounterConfigFixture;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EncounterRegistryTest {
    private static final List<String> RESOURCE_NAMES = List.of("rescue.yml");
    private final EncounterLoader loader = mock(EncounterLoader.class);
    private final AreaCatalog areas = TestAreas.catalog();
    private final EncounterMapper mapper = new EncounterMapper(areas);
    private final EncounterValidator validator = new EncounterValidator(List.of(
            new EncounterFieldsRule(), new EncounterSpawnRule(), new EncounterWavesRule(TestGameplaySourceCatalog.vanilla())));

    @Nested
    class Load {

        @Test
        void indexesValidatedDomainDefinitionsById() throws IOException {
            // Arrange
            var config = EncounterConfigFixture.valid();
            when(loader.loadAll(RESOURCE_NAMES)).thenReturn(List.of(config));

            // Act
            var registry = new EncounterRegistry(loader, validator, mapper, areas, RESOURCE_NAMES);
            Throwable mutation = catchThrowable(() -> registry.getAll().clear());

            // Assert
            assertThat(registry.getAll()).containsOnlyKeys(EncounterId.of(config.getId()));
            assertThat(registry.getAll().get(EncounterId.of(config.getId()))).isEqualTo(mapper.apply(config));
            assertThat(mutation).isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void rejectsInvalidDefinitionsBeforeMapping() throws IOException {
            // Arrange
            var config = EncounterConfigFixture.valid();
            config.getWaves().getFirst().getEnemies().getFirst().setAmount(0);
            when(loader.loadAll(RESOURCE_NAMES)).thenReturn(List.of(config));

            // Act
            Throwable thrown = catchThrowable(() ->
                    new EncounterRegistry(loader, validator, mapper, areas, RESOURCE_NAMES));

            // Assert
            assertThat(thrown).isInstanceOf(InvalidDefinitionException.class)
                    .hasMessageContaining("Encounter validation failed")
                    .hasMessageContaining("amount");
        }

        @Test
        void rejectsDuplicateIds() throws IOException {
            // Arrange
            var config = EncounterConfigFixture.valid();
            when(loader.loadAll(RESOURCE_NAMES)).thenReturn(List.of(config, config));

            // Act
            Throwable thrown = catchThrowable(() ->
                    new EncounterRegistry(loader, validator, mapper, areas, RESOURCE_NAMES));

            // Assert
            assertThat(thrown).isInstanceOf(InvalidDefinitionException.class)
                    .hasMessageContaining("Encounter validation failed");
        }

        @Test
        void wrapsFileErrors() throws IOException {
            // Arrange
            var cause = new IOException("read failed");
            when(loader.loadAll(RESOURCE_NAMES)).thenThrow(cause);

            // Act
            Throwable thrown = catchThrowable(() ->
                    new EncounterRegistry(loader, validator, mapper, areas, RESOURCE_NAMES));

            // Assert
            assertThat(thrown).isInstanceOf(EncounterException.class).hasCause(cause);
        }
    }
}
