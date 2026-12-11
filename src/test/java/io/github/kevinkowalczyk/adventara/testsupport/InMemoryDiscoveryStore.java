package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.application.port.outbound.DiscoveryStore;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.PlayerDiscoveries;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Map-backed discovery store that records the order of adds and dirty marks. */
public final class InMemoryDiscoveryStore implements DiscoveryStore {
    private final Map<UUID, Map<WorldId, Set<StructureDiscovery>>> discoveries = new HashMap<>();
    private final List<String> operations = new ArrayList<>();

    /** @return chronological "add" and "markDirty" operations */
    public List<String> operations() {
        return List.copyOf(operations);
    }

    @Override
    public PlayerDiscoveries getAll(UUID player) {
        return new PlayerDiscoveries(player, discoveries.getOrDefault(player, Map.of()));
    }

    @Override
    public boolean add(UUID player, WorldId worldId, StructureDiscovery discovery) {
        operations.add("add");
        return discoveries.computeIfAbsent(player, ignored -> new HashMap<>())
                .computeIfAbsent(worldId, ignored -> new HashSet<>()).add(discovery);
    }

    @Override
    public void markDirty(UUID player) {
        operations.add("markDirty");
    }
}
