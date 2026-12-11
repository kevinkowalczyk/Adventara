package io.github.kevinkowalczyk.adventara.encounters.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterDefinitionSource;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.PlayerEncounterStatuses;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.Encounter;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterStatus;
import io.github.kevinkowalczyk.adventara.encounters.application.port.outbound.EncounterStatusStore;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class EncounterQueryServicesTest {
    private final UUID player = UUID.randomUUID();

    @Nested
    class AllFor {

        @Test
        void returnsTheStatusesOfThePlayer() {
            // Arrange
            EncounterStatusStore statuses = mock(EncounterStatusStore.class);
            when(statuses.getAll(player)).thenReturn(new PlayerEncounterStatuses(player, Map.of(EncounterId.of("boss"), EncounterStatus.COMPLETED)));

            // Act
            PlayerEncounterStatuses result = new EncounterStatusQueryService(statuses).allFor(player);

            // Assert
            assertThat(result.statuses())
                    .containsExactly(Map.entry(EncounterId.of("boss"), EncounterStatus.COMPLETED));
        }
    }

    @Nested
    class EncounterIds {

        @Test
        void listsConfiguredEncounterIdsAsAnImmutableSet() {
            // Arrange
            EncounterDefinitionSource definitions = mock(EncounterDefinitionSource.class);
            Encounter boss = mock(Encounter.class);
            when(definitions.getAll()).thenReturn(Map.of(EncounterId.of("boss"), boss, EncounterId.of("wave"), boss));

            // Act
            var ids = new EncounterCatalogQueryService(definitions).encounterIds();

            // Assert
            assertThat(ids).containsExactlyInAnyOrder(EncounterId.of("boss"), EncounterId.of("wave"));
            assertThatThrownBy(() -> ids.add(EncounterId.of("other")))
                    .isInstanceOf(UnsupportedOperationException.class);
        }
    }
}
