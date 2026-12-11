package io.github.kevinkowalczyk.adventara.exploration.application.service;

import io.github.kevinkowalczyk.adventara.exploration.application.port.outbound.DiscoveryStore;
import io.github.kevinkowalczyk.adventara.exploration.application.port.inbound.DiscoveredStructureQuery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.StructureDiscovery;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Serves discoveries from the cached player state as an immutable snapshot. */
@Service
@RequiredArgsConstructor
public class DiscoveredStructureQueryService implements DiscoveredStructureQuery {
    private final DiscoveryStore discoveries;

    @Override
    public Map<UUID, Set<StructureDiscovery>> discoveriesOf(UUID player) {
        Map<UUID, Set<StructureDiscovery>> snapshot = new HashMap<>();
        discoveries.getAll(player).forEach((world, structures) ->
                snapshot.put(world, Set.copyOf(structures)));
        return Map.copyOf(snapshot);
    }
}
