package io.github.kevinkowalczyk.adventara.blocktracker.domain;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.shared.domain.ChunkKeys;


/**
 * A block in a world. The chunk key and the index inside the chunk are derived from the
 * coordinates, so callers never pass chunk coordinates separately.
 *
 * <p>The index encoding is part of the stored format: existing {@code placed_blocks} rows
 * contain these values, so it must not change.
 */
public record BlockPosition(WorldId world, int x, int y, int z) {

    private static final int Y_OFFSET = 64;
    private static final int LOCAL_MASK = 0xF;

    public int chunkX() {
        return x >> 4;
    }

    public int chunkZ() {
        return z >> 4;
    }

    public long chunkKey() {
        return ChunkKeys.of(chunkX(), chunkZ());
    }

    /** Index of the block inside its chunk; valid for world heights from -64 upwards. */
    public int localIndex() {
        return ((y + Y_OFFSET) << 8) | ((z & LOCAL_MASK) << 4) | (x & LOCAL_MASK);
    }

    public BlockPosition offset(int dx, int dy, int dz) {
        return new BlockPosition(world, x + dx, y + dy, z + dz);
    }
}
