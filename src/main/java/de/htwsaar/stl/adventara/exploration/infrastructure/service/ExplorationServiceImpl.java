package de.htwsaar.stl.adventara.exploration.infrastructure.service;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureDiscovery;
import de.htwsaar.stl.adventara.exploration.domain.model.StructureLocation;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.PlayerDiscoveryCache;
import de.htwsaar.stl.adventara.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventPublisher;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ExplorationServiceImpl implements ExplorationService {

    private final PlayerDataCache playerDataCache;
    private final PlayerDiscoveryCache discoveryCache;
    private final DomainEventPublisher eventPublisher;

    @Override
    public boolean discover(UUID player, UUID worldId, StructureLocation structure) {
        boolean newlyDiscovered = discoveryCache.add(
                player,
                worldId,
                new StructureDiscovery(
                        structure.type(),
                        structure.structureKey()
                )
        );

        if (!newlyDiscovered) {
            return false;
        }

        playerDataCache.markDirty(player);

        eventPublisher.publish(
                new StructureDiscoveredEvent(
                        player,
                        worldId,
                        structure.type(),
                        structure.structureKey()
                )
        );

        return true;
    }

}
