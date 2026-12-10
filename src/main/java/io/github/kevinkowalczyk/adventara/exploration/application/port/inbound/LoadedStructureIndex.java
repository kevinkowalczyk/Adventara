package io.github.kevinkowalczyk.adventara.exploration.application.port.inbound;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureLocation;
import java.util.Set;

/** Keeps the index of structures in loaded chunks current. */
public interface LoadedStructureIndex {
    /** Stores the scan result of a freshly loaded chunk, also when it has no structures. */
    void chunkLoaded(WorldId worldId, int chunkX, int chunkZ, Set<StructureLocation> structures);

    /** Forgets an unloaded chunk. */
    void chunkUnloaded(WorldId worldId, int chunkX, int chunkZ);
}
