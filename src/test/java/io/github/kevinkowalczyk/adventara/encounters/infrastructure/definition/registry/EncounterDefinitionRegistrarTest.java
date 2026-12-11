package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.registry;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRepository;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.Encounter;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.database.EncounterDefinitionRecord;
import java.util.Map;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EncounterDefinitionRegistrarTest {
    private final EncounterRegistry registry = mock(EncounterRegistry.class);
    private final EncounterDefinitionRepository definitions =
            mock(EncounterDefinitionRepository.class);
    private final EncounterDefinitionRegistrar registrar =
            new EncounterDefinitionRegistrar(registry, definitions);

    @Nested
    class RegisterDefinitions {

        @Test
        void upsertsLoadedKeysInStableOrderOnlyWhenExplicitlyCalled() {
            // Arrange
            when(registry.getAll()).thenReturn(Map.of(EncounterId.of("zebra"), mock(Encounter.class),
                    EncounterId.of("alpha"), mock(Encounter.class)));
            verifyNoInteractions(definitions);

            // Act
            registrar.registerDefinitions();

            // Assert
            var order = inOrder(definitions);
            order.verify(definitions).upsert(new EncounterDefinitionRecord("alpha"));
            order.verify(definitions).upsert(new EncounterDefinitionRecord("zebra"));
            order.verifyNoMoreInteractions();
        }

        @Test
        void emptyCatalogueNeitherWritesNorDeletesHistory() {
            // Arrange
            when(registry.getAll()).thenReturn(Map.of());

            // Act
            registrar.registerDefinitions();

            // Assert
            verifyNoInteractions(definitions);
        }

        @Test
        void propagatesARegistrationFailureAndPreventsStartupFromContinuing() {
            // Arrange
            when(registry.getAll()).thenReturn(Map.of(EncounterId.of("rescue"), mock(Encounter.class)));
            when(definitions.upsert(new EncounterDefinitionRecord("rescue")))
                    .thenThrow(new IllegalStateException("database unavailable"));

            // Act & Assert
            assertThatThrownBy(registrar::registerDefinitions)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("database unavailable");
        }
    }
}
