package io.github.kevinkowalczyk.adventara.exploration.application.port.outbound;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.PlayerDiscoveries;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import java.util.UUID;

/** Holds the structure discoveries of loaded players. Calls are synchronous and in-memory. */
public interface DiscoveryStore {
    /**
     * @param player owner of the discoveries
     * @return immutable snapshot grouped by world, empty for unknown players
     */
    PlayerDiscoveries getAll(UUID player);

    /**
     * Adds one discovery without marking the player dirty.
     *
     * @return {@code true} only when this player had not discovered the same structure in this
     *         world before
     */
    boolean add(UUID player, WorldId worldId, StructureDiscovery discovery);

    /** Marks the player's data as changed after a new discovery was added. */
    void markDirty(UUID player);
}
