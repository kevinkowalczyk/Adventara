package io.github.kevinkowalczyk.adventara.exploration.application.port.inbound;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import java.util.UUID;

/** Records structure discoveries from player movement. */
public interface StructureDiscoveryRecorder {
    /**
     * Checks the structures of the chunk the player moved into and records every structure whose
     * pieces contain the position. A structure counts once per player, world, type and key; each
     * new discovery marks the player dirty and then publishes a discovery event.
     *
     * @param player player who moved
     * @param worldId world the player is in
     * @param chunkX chunk X coordinate of the destination
     * @param chunkZ chunk Z coordinate of the destination
     * @param x destination X
     * @param y destination Y
     * @param z destination Z
     */
    void recordPosition(UUID player, WorldId worldId, int chunkX, int chunkZ,
                        double x, double y, double z);
}
