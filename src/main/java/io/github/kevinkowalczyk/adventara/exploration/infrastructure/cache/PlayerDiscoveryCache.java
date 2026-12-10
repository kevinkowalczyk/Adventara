package io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.exploration.application.port.outbound.DiscoveryStore;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Stores the structures discovered by currently loaded players, grouped by
 * world. Loading existing discoveries through {@link #replaceAll(UUID, Map)}
 * does not mark player data dirty; that responsibility belongs to the service
 * handling a new discovery.
 */
public interface PlayerDiscoveryCache extends DiscoveryStore {


    /**
     * Atomically replaces a player's complete cached state with data loaded
     * from persistent storage. Both the world map and its sets are copied.
     */
    void replaceAll(UUID player, Map<UUID, Set<StructureDiscovery>> discoveriesByWorld);

    /**
     * Adds one discovery.
     *
     * @return {@code true} only when this player had not discovered the same
     *         structure in this world before
     */
    @Override
    boolean add(UUID player, UUID worldId, StructureDiscovery discovery);

    /** Returns an immutable snapshot grouped by world. */
    @Override
    Map<UUID, Set<StructureDiscovery>> getAll(UUID player);

    /** Removes and returns an immutable snapshot of the player's discoveries. */
    Map<UUID, Set<StructureDiscovery>> remove(UUID player);

    /** Returns deep immutable snapshots for every cached player. */
    Map<UUID, Map<UUID, Set<StructureDiscovery>>> getAllCached();

}
