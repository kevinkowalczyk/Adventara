package io.github.kevinkowalczyk.adventara.exploration.application.service;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.exploration.domain.events.StructureDiscoveredEvent;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureLocation;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructurePieceBounds;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryDiscoveryStore;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryStructureLocationStore;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingDomainEventPublisher;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class StructureDiscoveryServiceTest {
    private static final UUID PLAYER = UUID.fromString("e761db2c-71b9-4790-882a-fb70bb29fcf4");
    private static final WorldId WORLD = WorldId.of(UUID.fromString("9298de69-2142-4e2a-b90f-88f364f5e53d"));
    private static final WorldId OTHER_WORLD = WorldId.of(UUID.fromString("2ab9c02e-002b-4616-9d66-a4a11fc16fef"));
    private static final StructureLocation CITY = new StructureLocation(
            StructureType.ANCIENT_CITY, 987_654L,
            List.of(new StructurePieceBounds(0, 0, 0, 10, 10, 10)));

    private final InMemoryStructureLocationStore structures = new InMemoryStructureLocationStore();
    private final InMemoryDiscoveryStore discoveries = new InMemoryDiscoveryStore();
    private final RecordingDomainEventPublisher events = new RecordingDomainEventPublisher();
    private final StructureDiscoveryService service =
            new StructureDiscoveryService(structures, discoveries, events);

    @Nested
    class Discovery {

        @Test
        void addsMarksDirtyAndPublishesInThatOrder() {
            // Arrange
            structures.putStructures(WORLD, 0, 0, Set.of(CITY));

            // Act
            service.recordPosition(PLAYER, WORLD, 0, 0, 5, 5, 5);

            // Assert
            assertThat(discoveries.operations()).containsExactly("add", "markDirty");
            assertThat(events.eventsOf(StructureDiscoveredEvent.class)).containsExactly(
                    new StructureDiscoveredEvent(PLAYER, WORLD, StructureType.ANCIENT_CITY, 987_654L));
        }

        @Test
        void doesNotRepeatAKnownDiscovery() {
            // Arrange
            structures.putStructures(WORLD, 0, 0, Set.of(CITY));
            service.recordPosition(PLAYER, WORLD, 0, 0, 5, 5, 5);

            // Act
            service.recordPosition(PLAYER, WORLD, 0, 0, 6, 5, 5);

            // Assert
            assertThat(discoveries.operations()).containsExactly("add", "markDirty", "add");
            assertThat(events.events()).hasSize(1);
        }

        @Test
        void treatsTheSameKeyInAnotherWorldAsNew() {
            // Arrange
            structures.putStructures(WORLD, 0, 0, Set.of(CITY));
            structures.putStructures(OTHER_WORLD, 0, 0, Set.of(CITY));

            // Act
            service.recordPosition(PLAYER, WORLD, 0, 0, 5, 5, 5);
            service.recordPosition(PLAYER, OTHER_WORLD, 0, 0, 5, 5, 5);

            // Assert
            assertThat(events.eventsOf(StructureDiscoveredEvent.class))
                    .extracting(StructureDiscoveredEvent::world).containsExactly(WORLD, OTHER_WORLD);
        }

        @Test
        void doesNothingWithoutStructuresInTheChunk() {
            // Act
            service.recordPosition(PLAYER, WORLD, 3, 4, 5, 5, 5);

            // Assert
            assertThat(discoveries.operations()).isEmpty();
            assertThat(events.events()).isEmpty();
        }

        @Test
        void reportsEveryOverlappingStructure() {
            // Arrange
            StructureLocation village = new StructureLocation(StructureType.VILLAGE, 42L,
                    List.of(new StructurePieceBounds(2, 2, 2, 8, 8, 8)));
            structures.putStructures(WORLD, 0, 0, Set.of(CITY, village));

            // Act
            service.recordPosition(PLAYER, WORLD, 0, 0, 5, 5, 5);

            // Assert
            assertThat(events.eventsOf(StructureDiscoveredEvent.class))
                    .extracting(StructureDiscoveredEvent::type)
                    .containsExactlyInAnyOrder(StructureType.ANCIENT_CITY, StructureType.VILLAGE);
            assertThat(discoveries.getAll(PLAYER).byWorld().get(WORLD)).hasSize(2);
        }
    }

    @Nested
    class Bounds {

        @Test
        void ignoresPositionsOutsideAllPieces() {
            // Arrange
            structures.putStructures(WORLD, 0, 0, Set.of(CITY));

            // Act
            service.recordPosition(PLAYER, WORLD, 0, 0, 50, 5, 5);

            // Assert
            assertThat(events.events()).isEmpty();
        }

        @Test
        void includesTheMinimumAndExcludesTheMaximum() {
            // Arrange
            structures.putStructures(WORLD, 0, 0, Set.of(CITY));

            // Act
            service.recordPosition(PLAYER, WORLD, 0, 0, 10, 5, 5);

            // Assert
            assertThat(events.events()).isEmpty();

            // Act
            service.recordPosition(PLAYER, WORLD, 0, 0, 0, 0, 0);

            // Assert
            assertThat(events.events()).hasSize(1);
        }
    }
}
