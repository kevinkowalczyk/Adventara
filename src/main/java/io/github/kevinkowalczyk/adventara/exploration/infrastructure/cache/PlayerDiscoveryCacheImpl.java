package io.github.kevinkowalczyk.adventara.exploration.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
public class PlayerDiscoveryCacheImpl implements PlayerDiscoveryCache {

    private final PlayerDataCache playerDataCache;

    public PlayerDiscoveryCacheImpl(PlayerDataCache playerDataCache) {
        this.playerDataCache = Objects.requireNonNull(playerDataCache, "playerDataCache");
    }

    private final Map<UUID, Map<UUID, Set<StructureDiscovery>>> discoveries = new ConcurrentHashMap<>();


    @Override
    public void replaceAll(
            UUID player,
            Map<UUID, Set<StructureDiscovery>> discoveriesByWorld
    ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(discoveriesByWorld, "discoveriesByWorld");

        Map<UUID, Set<StructureDiscovery>> loaded = new ConcurrentHashMap<>();
        discoveriesByWorld.forEach((worldId, worldDiscoveries) -> {
            Objects.requireNonNull(worldId, "worldId");
            Objects.requireNonNull(worldDiscoveries, "worldDiscoveries");

            Set<StructureDiscovery> copied = ConcurrentHashMap.newKeySet();
            copied.addAll(Set.copyOf(worldDiscoveries));
            loaded.put(worldId, copied);
        });

        discoveries.put(player, loaded);
    }

    @Override
    public boolean add(
            UUID player,
            UUID worldId,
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
    public Map<UUID, Set<StructureDiscovery>> getAll(UUID player) {
        return snapshot(discoveries.get(player));
    }

    @Override
    public Map<UUID, Set<StructureDiscovery>> remove(UUID player) {
        return snapshot(discoveries.remove(player));
    }

    @Override
    public Map<UUID, Map<UUID, Set<StructureDiscovery>>> getAllCached() {
        return discoveries.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        entry -> snapshot(entry.getValue())
                ));
    }

    private Map<UUID, Set<StructureDiscovery>> snapshot(
            Map<UUID, Set<StructureDiscovery>> discoveriesByWorld
    ) {
        if (discoveriesByWorld == null || discoveriesByWorld.isEmpty()) {
            return Map.of();
        }

        return discoveriesByWorld.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        entry -> Set.copyOf(entry.getValue())
                ));
    }

}
