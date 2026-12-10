package io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;


/** Follows the chunks that are loaded in the world. */
public interface ChunkTracking {

    /**
     * A chunk became loaded. Newly generated chunks have a known empty base; all others
     * get their stored markers loaded asynchronously.
     */
    void chunkLoaded(WorldId world, int chunkX, int chunkZ, boolean newChunk);

    /** A chunk was unloaded. Unconfirmed changes stay cached until persistence succeeds. */
    void chunkUnloaded(WorldId world, int chunkX, int chunkZ);
}
