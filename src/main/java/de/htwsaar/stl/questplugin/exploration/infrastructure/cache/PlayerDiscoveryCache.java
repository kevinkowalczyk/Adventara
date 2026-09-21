package de.htwsaar.stl.questplugin.exploration.infrastructure.cache;

import de.htwsaar.stl.questplugin.exploration.domain.model.StructureDiscovery;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Stores the structures discovered by currently loaded players, grouped by
 * world. Loading existing discoveries through {@link #addAll(UUID, UUID, Set)}
 * does not mark player data dirty; that responsibility belongs to the service
 * handling a new discovery.
 */
public interface PlayerDiscoveryCache {

    /** Adds discoveries loaded from persistent storage. */
    void addAll(UUID player, UUID worldId, Set<StructureDiscovery> structures);

    /**
     * Adds one discovery.
     *
     * @return {@code true} only when this player had not discovered the same
     *         structure in this world before
     */
    boolean add(UUID player, UUID worldId, StructureDiscovery discovery);

    /** Returns an immutable snapshot grouped by world. */
    Map<UUID, Set<StructureDiscovery>> getAll(UUID player);

    /** Removes and returns an immutable snapshot of the player's discoveries. */
    Map<UUID, Set<StructureDiscovery>> remove(UUID player);

}
