package io.github.kevinkowalczyk.adventara.exploration.application.service;

import io.github.kevinkowalczyk.adventara.exploration.application.port.outbound.DiscoveryStore;
import io.github.kevinkowalczyk.adventara.exploration.application.port.inbound.DiscoveredStructureQuery;
import io.github.kevinkowalczyk.adventara.exploration.domain.model.PlayerDiscoveries;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Serves discoveries from the cached player state as an immutable snapshot. */
@Service
@RequiredArgsConstructor
public class DiscoveredStructureQueryService implements DiscoveredStructureQuery {
    private final DiscoveryStore discoveries;

    @Override
    public PlayerDiscoveries discoveriesOf(UUID player) {
        return discoveries.getAll(player);
    }
}
