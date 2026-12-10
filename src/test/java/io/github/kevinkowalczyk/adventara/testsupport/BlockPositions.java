package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;


public final class BlockPositions {

    private BlockPositions() {}

    /** The block of a chunk that is stored under the given index. */
    public static BlockPosition at(WorldId world, int chunkX, int chunkZ, int localIndex) {
        int x = chunkX * 16 + (localIndex & 0xF);
        int z = chunkZ * 16 + ((localIndex >> 4) & 0xF);
        int y = (localIndex >> 8) - 64;
        return new BlockPosition(world, x, y, z);
    }
}
