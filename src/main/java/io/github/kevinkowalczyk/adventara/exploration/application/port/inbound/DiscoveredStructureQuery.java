package io.github.kevinkowalczyk.adventara.exploration.application.port.inbound;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Read-only access to the structures discovered by loaded players. */
public interface DiscoveredStructureQuery {
    /**
     * @param player owner of the discoveries
     * @return immutable snapshot per world UUID, empty for unknown players
     */
    Map<UUID, Set<StructureDiscovery>> discoveriesOf(UUID player);
}
