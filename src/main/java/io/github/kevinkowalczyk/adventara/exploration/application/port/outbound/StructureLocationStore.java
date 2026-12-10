package io.github.kevinkowalczyk.adventara.exploration.application.port.outbound;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureLocation;
import java.util.Set;
import java.util.UUID;

/** Holds the structures of the currently loaded chunks. Safe to read from movement handlers. */
public interface StructureLocationStore {
    /**
     * @return the structures scanned for the chunk, empty for unknown or structure-free chunks
     */
    Set<StructureLocation> getStructures(UUID worldId, int chunkX, int chunkZ);

    /** Stores the scan result of a chunk, also an empty one, replacing any previous result. */
    void putStructures(UUID worldId, int chunkX, int chunkZ, Set<StructureLocation> structures);

    /** Forgets the chunk, and the world's index once no chunk is left. */
    void removeChunk(UUID worldId, int chunkX, int chunkZ);
}
