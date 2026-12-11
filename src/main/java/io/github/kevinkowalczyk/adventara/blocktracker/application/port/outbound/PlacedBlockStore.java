package io.github.kevinkowalczyk.adventara.blocktracker.application.port.outbound;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;


/**
 * In-memory placed-block markers per world and chunk. Every operation is atomic per chunk.
 * Changes are retained until persistence confirms them, even after the chunk was unloaded.
 */
public interface PlacedBlockStore {

    void add(BlockPosition position);

    /** @return the classification before removal, including UNKNOWN while the chunk is loading */
    BlockPlacementStatus remove(BlockPosition position);

    /** UNKNOWN while the chunk is inactive or its stored markers have not been loaded. */
    BlockPlacementStatus status(BlockPosition position);

    /**
     * Marks the chunk active, reusing retained data.
     *
     * @return whether stored markers still have to be loaded
     */
    boolean activate(WorldId world, int chunkX, int chunkZ);

    /** New Minecraft chunks have a known empty base and need no database query. */
    void initializeEmpty(WorldId world, int chunkX, int chunkZ);

    /** Marks the chunk inactive and invalidates an outstanding load; dirty data is retained. */
    void unload(WorldId world, int chunkX, int chunkZ);
}
