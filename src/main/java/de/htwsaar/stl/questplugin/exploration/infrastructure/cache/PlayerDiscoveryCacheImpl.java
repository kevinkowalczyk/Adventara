package de.htwsaar.stl.questplugin.exploration.infrastructure.cache;

import de.htwsaar.stl.questplugin.exploration.domain.model.StructureDiscovery;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
public class PlayerDiscoveryCacheImpl implements PlayerDiscoveryCache {

    private final Map<UUID, Map<UUID, Set<StructureDiscovery>>> discoveries = new ConcurrentHashMap<>();

    @Override
    public void addAll(
            UUID player,
            UUID worldId,
            Set<StructureDiscovery> structures
    ) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(worldId, "worldId");
        Objects.requireNonNull(structures, "structures");

        discoveries
                .computeIfAbsent(player, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(worldId, k -> ConcurrentHashMap.newKeySet())
                .addAll(Set.copyOf(structures));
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

        return discoveries
                .computeIfAbsent(player, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(worldId, k -> ConcurrentHashMap.newKeySet())
                .add(discovery);
    }

    @Override
    public Map<UUID, Set<StructureDiscovery>> getAll(UUID player) {
        return snapshot(discoveries.get(player));
    }

    @Override
    public Map<UUID, Set<StructureDiscovery>> remove(UUID player) {
        return snapshot(discoveries.remove(player));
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
