package io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureLocation;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static io.github.kevinkowalczyk.adventara.testsupport.ConcurrentTestActions.runConcurrently;

class StructureCacheTest {

    private static final WorldId WORLD_ID = WorldId.of(UUID.fromString("9be5636c-ec7e-4b34-952e-c39038af3fb3"));
    private static final WorldId OTHER_WORLD_ID = WorldId.of(UUID.fromString("09815126-af53-449f-aedc-520c9250064f"));

    private static final int CHUNK_X = 12;
    private static final int CHUNK_Z = -7;

    private static final StructureLocation ANCIENT_CITY =
            new StructureLocation(StructureType.ANCIENT_CITY, 1_234L);

    private static final StructureLocation VILLAGE =
            new StructureLocation(StructureType.VILLAGE, 5_678L);

    private StructureCache cache;

    @BeforeEach
    void setUp() {
        cache = new StructureCache();
    }

    @Nested
    class PutStructures {

        @Test
        void storesAllStructuresForTheChunk() {
            // Act
            cache.putStructures(WORLD_ID, CHUNK_X, CHUNK_Z, Set.of(ANCIENT_CITY, VILLAGE));

            // Assert
            assertThat(cache.getStructures(WORLD_ID, CHUNK_X, CHUNK_Z))
                    .as("cached chunk should contain every detected structure")
                    .containsExactlyInAnyOrder(ANCIENT_CITY, VILLAGE);
        }

        @Test
        void cachesAnEmptyScanResult() {
            // Act
            cache.putStructures(WORLD_ID, CHUNK_X, CHUNK_Z, Set.of());

            // Assert
            assertThat(cache.getStructures(WORLD_ID, CHUNK_X, CHUNK_Z))
                    .as("chunk without structures should return an empty set")
                    .isEmpty();
        }

        @Test
        void makesADefensiveCopy() {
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
    }

    @Nested
    class GetStructures {

        @Test
        void keepsWorldsAndChunksIsolated() {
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
        void keepsPublishedGeometryImmutable() {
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
    }

    @Nested
    class RemoveChunk {

        @Test
        void onlyRemovesTheRequestedChunk() {
            // Arrange
            cache.putStructures(WORLD_ID, CHUNK_X, CHUNK_Z, Set.of(ANCIENT_CITY));
            cache.putStructures(WORLD_ID, CHUNK_X + 1, CHUNK_Z, Set.of(VILLAGE));

            // Act
            cache.removeChunk(WORLD_ID, CHUNK_X, CHUNK_Z);

            // Assert
            assertThat(cache.getStructures(WORLD_ID, CHUNK_X, CHUNK_Z))
                    .as("removed chunk should no longer be cached")
                    .isEmpty();
            assertThat(cache.getStructures(WORLD_ID, CHUNK_X + 1, CHUNK_Z))
                    .as("neighboring chunk should remain cached")
                    .containsExactly(VILLAGE);
        }

        @Test
        void doesNotDiscardAConcurrentInsertionOfTheLastChunk() throws Exception {
            // Arrange
            for (int iteration = 0; iteration < 100; iteration++) {
                WorldId worldId = WorldId.of(new UUID(0, iteration));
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
}
