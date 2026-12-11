package io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.application.port.outbound.DiscoveryStore;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.PlayerDiscoveries;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Stores the structures discovered by currently loaded players, grouped by world. Loading existing
 * discoveries through {@link #replaceAll(PlayerDiscoveries)} does not mark player data dirty; that
 * responsibility belongs to the service handling a new discovery.
 */
@Component
public final class PlayerDiscoveryCache implements DiscoveryStore {

    private final PlayerDataCache playerDataCache;

    public PlayerDiscoveryCache(PlayerDataCache playerDataCache) {
        this.playerDataCache = Objects.requireNonNull(playerDataCache, "playerDataCache");
    }

    private final Map<UUID, Map<WorldId, Set<StructureDiscovery>>> discoveries = new ConcurrentHashMap<>();


    /**
     * Atomically replaces a player's complete cached state with data loaded from persistent
     * storage. The world map and its sets are copied into mutable concurrent collections.
     */
    public void replaceAll(PlayerDiscoveries snapshot) {
        Map<WorldId, Set<StructureDiscovery>> loaded = new ConcurrentHashMap<>();
        snapshot.byWorld().forEach((worldId, worldDiscoveries) -> {
            Set<StructureDiscovery> copied = ConcurrentHashMap.newKeySet();
            copied.addAll(worldDiscoveries);
            loaded.put(worldId, copied);
        });

        discoveries.put(snapshot.player(), loaded);
    }

    @Override
    public boolean add(
            UUID player,
            WorldId worldId,
            StructureDiscovery discovery
    ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(worldId, "worldId");
        Objects.requireNonNull(discovery, "discovery");

        boolean[] added = {false};
        // Serialize with replacement/removal so a write cannot target a detached world map.
        discoveries.compute(player, (ignored, byWorld) -> {
            if (byWorld == null) {
                byWorld = new ConcurrentHashMap<>();
            }
            added[0] = byWorld.computeIfAbsent(worldId, key -> ConcurrentHashMap.newKeySet())
                    .add(discovery);
            return byWorld;
        });
        return added[0];
    }

    @Override
    public void markDirty(UUID player) {
        playerDataCache.markDirty(player);
    }

    @Override
    public PlayerDiscoveries getAll(UUID player) {
        return snapshotOf(player, discoveries.get(player));
    }

    /** Removes and returns an immutable snapshot of the player's discoveries. */
    public PlayerDiscoveries remove(UUID player) {
        return snapshotOf(player, discoveries.remove(player));
    }

    /** Returns deep immutable snapshots for every cached player. */
    public List<PlayerDiscoveries> getAllCached() {
        return List.copyOf(discoveries.entrySet().stream()
                .map(entry -> snapshotOf(entry.getKey(), entry.getValue()))
                .toList());
    }

    private static PlayerDiscoveries snapshotOf(
            UUID player,
            Map<WorldId, Set<StructureDiscovery>> discoveriesByWorld
    ) {
        return discoveriesByWorld == null
                ? PlayerDiscoveries.empty(player)
                : new PlayerDiscoveries(player, discoveriesByWorld);
    }

}
