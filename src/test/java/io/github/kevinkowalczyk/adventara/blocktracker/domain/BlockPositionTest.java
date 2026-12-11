package io.github.kevinkowalczyk.adventara.blocktracker.domain;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.shared.domain.ChunkKeys;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BlockPositionTest {

    private static final WorldId WORLD = WorldId.of(UUID.fromString("a1f0f4c0-6a8f-4b3e-9b3b-4c4e0a0e5a10"));

    @Nested
    class ChunkAndLocalIndex {

        @ParameterizedTest(name = "({0}, {1}, {2}) is chunk ({3}, {4}) with index {5}")
        @CsvSource({
                "0, 0, 0, 0, 0, 16384",
                "15, 0, 15, 0, 0, 16639",
                "16, 0, 16, 1, 1, 16384",
                "-1, -64, -1, -1, -1, 255",
                "-16, 319, -17, -1, -2, 98288",
                "-17, 63, 31, -2, 1, 32767"
        })
        void derivesChunkAndLocalIndexFromTheCoordinates(
                int x, int y, int z, int chunkX, int chunkZ, int index) {
            // Arrange
            var position = new BlockPosition(WORLD, x, y, z);

            // Assert
            assertThat(position.chunkX()).isEqualTo(chunkX);
            assertThat(position.chunkZ()).isEqualTo(chunkZ);
            assertThat(position.chunkKey()).isEqualTo(ChunkKeys.of(chunkX, chunkZ));
            assertThat(position.localIndex()).as("stored rows depend on this encoding").isEqualTo(index);
        }
    }

    @Nested
    class Offset {

        @Test
        void movesWithinTheSameWorldAcrossChunkBoundaries() {
            // Arrange
            var position = new BlockPosition(WORLD, 15, 70, -1);

            // Act
            var moved = position.offset(1, 0, 0);

            // Assert
            assertThat(moved).isEqualTo(new BlockPosition(WORLD, 16, 70, -1));
            assertThat(moved.chunkKey()).isNotEqualTo(position.chunkKey());
            assertThat(moved.chunkZ()).isEqualTo(position.chunkZ());
        }
    }
}
