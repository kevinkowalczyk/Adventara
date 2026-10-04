package de.htwsaar.stl.adventara.exploration.infrastructure.cache;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureLocation;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static de.htwsaar.stl.adventara.testsupport.ConcurrentTestActions.runConcurrently;

class StructureCacheTest {

    private static final UUID WORLD_ID = UUID.fromString("9be5636c-ec7e-4b34-952e-c39038af3fb3");
    private static final UUID OTHER_WORLD_ID = UUID.fromString("09815126-af53-449f-aedc-520c9250064f");

    private static final int CHUNK_X = 12;
    private static final int CHUNK_Z = -7;

    private static final StructureLocation ANCIENT_CITY =
            new StructureLocation(StructureType.ANCIENT_CITY, 1_234L);

    private static final StructureLocation VILLAGE =
            new StructureLocation(StructureType.VILLAGE, 5_678L);

    private StructureCache cache;

    @BeforeEach
    void setUp() {
        cache = new StructureCacheImpl();
    }

    @Test
    void putStructures_ShouldStoreAllStructuresForChunk() {
        // Act
        cache.putStructures(WORLD_ID, CHUNK_X, CHUNK_Z, Set.of(ANCIENT_CITY, VILLAGE));

        // Assert
        assertThat(cache.containsChunk(WORLD_ID, CHUNK_X, CHUNK_Z))
                .as("scanned chunk should be marked as cached")
                .isTrue();
        assertThat(cache.getStructures(WORLD_ID, CHUNK_X, CHUNK_Z))
                .as("cached chunk should contain every detected structure")
                .containsExactlyInAnyOrder(ANCIENT_CITY, VILLAGE);
    }

    @Test
    void putStructures_ShouldCacheEmptyScanResult() {
        // Act
        cache.putStructures(WORLD_ID, CHUNK_X, CHUNK_Z, Set.of());

        // Assert
        assertThat(cache.containsChunk(WORLD_ID, CHUNK_X, CHUNK_Z))
                .as("empty scan result should still mark chunk as cached")
                .isTrue();
        assertThat(cache.getStructures(WORLD_ID, CHUNK_X, CHUNK_Z))
                .as("chunk without structures should return an empty set")
                .isEmpty();
    }

    @Test
    void putStructures_ShouldMakeDefensiveCopy() {
        // Arrange
        Set<StructureLocation> mutableStructures = new HashSet<>();
        mutableStructures.add(ANCIENT_CITY);

        // Act
        cache.putStructures(WORLD_ID, CHUNK_X, CHUNK_Z, mutableStructures);
        mutableStructures.add(VILLAGE);

        // Assert
        assertThat(cache.getStructures(WORLD_ID, CHUNK_X, CHUNK_Z))
                .as("caller mutations should not alter cached scan result")
                .containsExactly(ANCIENT_CITY);
    }

    @Test
    void getStructures_ShouldKeepWorldsAndChunksIsolated() {
        // Act
        cache.putStructures(WORLD_ID, CHUNK_X, CHUNK_Z, Set.of(ANCIENT_CITY));
        cache.putStructures(OTHER_WORLD_ID, CHUNK_X, CHUNK_Z, Set.of(VILLAGE));

        // Assert
        assertThat(cache.getStructures(WORLD_ID, CHUNK_X, CHUNK_Z))
                .as("first world should retain its own structures")
                .containsExactly(ANCIENT_CITY);
        assertThat(cache.getStructures(OTHER_WORLD_ID, CHUNK_X, CHUNK_Z))
                .as("second world should retain its own structures")
                .containsExactly(VILLAGE);
        assertThat(cache.getStructures(WORLD_ID, CHUNK_X + 1, CHUNK_Z))
                .as("uncached neighboring chunk should be empty")
                .isEmpty();
    }

    @Test
    void removeChunk_ShouldOnlyRemoveRequestedChunk() {
        // Arrange
        cache.putStructures(WORLD_ID, CHUNK_X, CHUNK_Z, Set.of(ANCIENT_CITY));
        cache.putStructures(WORLD_ID, CHUNK_X + 1, CHUNK_Z, Set.of(VILLAGE));

        // Act
        cache.removeChunk(WORLD_ID, CHUNK_X, CHUNK_Z);

        // Assert
        assertThat(cache.containsChunk(WORLD_ID, CHUNK_X, CHUNK_Z))
                .as("removed chunk should no longer be cached")
                .isFalse();
        assertThat(cache.getStructures(WORLD_ID, CHUNK_X + 1, CHUNK_Z))
                .as("neighboring chunk should remain cached")
                .containsExactly(VILLAGE);
    }

    @Test
    void removeWorld_ShouldOnlyRemoveRequestedWorld() {
        // Arrange
        cache.putStructures(WORLD_ID, CHUNK_X, CHUNK_Z, Set.of(ANCIENT_CITY));
        cache.putStructures(OTHER_WORLD_ID, CHUNK_X, CHUNK_Z, Set.of(VILLAGE));

        // Act
        cache.removeWorld(WORLD_ID);

        // Assert
        assertThat(cache.containsChunk(WORLD_ID, CHUNK_X, CHUNK_Z))
                .as("removed world should have no cached chunks")
                .isFalse();
        assertThat(cache.getStructures(OTHER_WORLD_ID, CHUNK_X, CHUNK_Z))
                .as("other worlds should remain cached")
                .containsExactly(VILLAGE);
    }

    @Test
    void getStructures_ShouldKeepPublishedGeometryImmutable() {
        // Arrange
        cache.putStructures(WORLD_ID, CHUNK_X, CHUNK_Z, Set.of(ANCIENT_CITY));

        // Act
        Set<StructureLocation> snapshot = cache.getStructures(WORLD_ID, CHUNK_X, CHUNK_Z);
        cache.putStructures(WORLD_ID, CHUNK_X, CHUNK_Z, Set.of(VILLAGE));

        // Assert
        assertThat(snapshot).as("a previously read scan must survive replacement").containsExactly(ANCIENT_CITY);
        assertThatThrownBy(snapshot::clear).as("movement readers must not mutate shared geometry")
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void removeLastChunk_ShouldNotDiscardAConcurrentInsertion() throws Exception {
        // Arrange
        for (int iteration = 0; iteration < 100; iteration++) {
            UUID worldId = new UUID(0, iteration);
            cache.putStructures(worldId, 0, 0, Set.of(ANCIENT_CITY));

            // Act
            runConcurrently(
                    () -> cache.removeChunk(worldId, 0, 0),
                    () -> cache.putStructures(worldId, 1, 0, Set.of(VILLAGE)));

            // Assert
            assertThat(cache.getStructures(worldId, 1, 0))
                    .as("removing the former last chunk must retain a parallel insertion in world %s", worldId)
                    .containsExactly(VILLAGE);
        }
    }
}
