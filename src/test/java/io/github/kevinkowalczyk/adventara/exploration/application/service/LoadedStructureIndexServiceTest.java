package io.github.kevinkowalczyk.adventara.exploration.application.service;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureLocation;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryStructureLocationStore;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LoadedStructureIndexServiceTest {
    private final WorldId world = WorldId.of(UUID.randomUUID());
    private final InMemoryStructureLocationStore store = new InMemoryStructureLocationStore();
    private final LoadedStructureIndexService index = new LoadedStructureIndexService(store);

    @Test
    void storesTheScanResultOfALoadedChunkAndForgetsItWhenUnloaded() {
        // Arrange
        StructureLocation village = new StructureLocation(StructureType.VILLAGE, 1L);

        // Act
        index.chunkLoaded(world, 1, 2, Set.of(village));

        // Assert
        assertThat(store.getStructures(world, 1, 2)).containsExactly(village);

        // Act
        index.chunkUnloaded(world, 1, 2);

        // Assert
        assertThat(store.getStructures(world, 1, 2)).isEmpty();
    }
}
