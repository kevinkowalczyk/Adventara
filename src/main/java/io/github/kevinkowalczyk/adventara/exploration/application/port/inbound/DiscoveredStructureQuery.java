package io.github.kevinkowalczyk.adventara.exploration.application.port.inbound;

import io.github.kevinkowalczyk.adventara.exploration.domain.model.PlayerDiscoveries;
import java.util.UUID;

/** Read-only access to the structures discovered by loaded players. */
public interface DiscoveredStructureQuery {
    /**
     * @param player owner of the discoveries
     * @return immutable snapshot grouped by world UUID, empty for unknown players
     */
    PlayerDiscoveries discoveriesOf(UUID player);
}
