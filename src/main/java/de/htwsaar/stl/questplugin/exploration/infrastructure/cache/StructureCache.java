package de.htwsaar.stl.questplugin.exploration.infrastructure.cache;

import de.htwsaar.stl.questplugin.exploration.domain.model.StructureLocation;

import java.util.Set;
import java.util.UUID;

public interface StructureCache {

    /**
     * Returns whether the structures for the chunk have already been scanned.
     * A cached chunk may deliberately contain no structures.
     */
    boolean containsChunk(UUID worldId, int chunkX, int chunkZ);

    /**
     * Returns all relevant structures in the chunk, or an empty set when the
     * chunk is not cached or contains no relevant structures.
     */
    Set<StructureLocation> getStructures(UUID worldId, int chunkX, int chunkZ);

    /**
     * Stores the complete scan result for a chunk. Empty results are cached as
     * well, preventing repeated structure scans while the chunk remains loaded.
     */
    void putStructures(
            UUID worldId,
            int chunkX,
            int chunkZ,
            Set<StructureLocation> structures
    );

    /**
     * Removes a chunk's scan result when the chunk is unloaded.
     */
    void removeChunk(UUID worldId, int chunkX, int chunkZ);

    /**
     * Removes all cached chunks belonging to a world.
     */
    void removeWorld(UUID worldId);

}
