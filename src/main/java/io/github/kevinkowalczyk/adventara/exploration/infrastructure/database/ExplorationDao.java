package io.github.kevinkowalczyk.adventara.exploration.infrastructure.database;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.PlayerDiscoveries;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureType;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Persists structures discovered by players.
 *
 * <p>A discovery is uniquely identified by player, world, structure type and
 * structure key. Write operations are idempotent, allowing autosave and logout
 * persistence to safely submit snapshots containing discoveries that were
 * stored previously.</p>
 */
public interface ExplorationDao {

    /**
     * Stores all discoveries for one player and world, ignoring entries that
     * already exist.
     */
    void insertAll(UUID player, WorldId worldId, Set<StructureDiscovery> discoveries);

    /** Stores one discovery, or does nothing when it already exists. */
    void insert(UUID player, WorldId worldId, StructureDiscovery discovery);

    /**
     * Finds one exact discovery without creating missing player or world rows.
     */
    Optional<StructureDiscovery> get(UUID player, WorldId worldId, StructureType type, long structureKey);

    /**
     * Returns all discoveries of a player in one world. Missing players and
     * worlds produce an empty set and are not created as a side effect.
     */
    Set<StructureDiscovery> getAll(UUID player, WorldId worldId);

    /**
     * Returns all discoveries of a player grouped by world id. This is used
     * during player loading to restore the complete in-memory discovery cache
     * without requiring Bukkit world access. Unknown players return an empty
     * snapshot and are not created as a side effect.
     */
    PlayerDiscoveries getAll(UUID player);

}
