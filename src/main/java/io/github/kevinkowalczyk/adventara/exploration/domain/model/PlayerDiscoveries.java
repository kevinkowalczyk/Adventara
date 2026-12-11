package io.github.kevinkowalczyk.adventara.exploration.domain.model;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Immutable snapshot of one player's structure discoveries, grouped by world id. The world map and
 * each world's set are copied.
 */
public record PlayerDiscoveries(UUID player, Map<WorldId, Set<StructureDiscovery>> byWorld) {

    public PlayerDiscoveries {
        Objects.requireNonNull(player, "player");
        Map<WorldId, Set<StructureDiscovery>> copied = new HashMap<>();
        byWorld.forEach((worldId, discoveries) -> copied.put(
                Objects.requireNonNull(worldId, "worldId"),
                Set.copyOf(Objects.requireNonNull(discoveries, "discoveries"))));
        byWorld = Map.copyOf(copied);
    }

    public static PlayerDiscoveries empty(UUID player) {
        return new PlayerDiscoveries(player, Map.of());
    }

    public boolean isEmpty() {
        return byWorld.isEmpty();
    }
}
