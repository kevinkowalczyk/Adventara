package de.htwsaar.stl.adventara.exploration.application.port;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureDiscovery;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Read access to the structure discoveries of loaded players. */
public interface DiscoveryStore {
    /**
     * @param player owner of the discoveries
     * @return immutable snapshot grouped by world, empty for unknown players
     */
    Map<UUID, Set<StructureDiscovery>> getAll(UUID player);
}
