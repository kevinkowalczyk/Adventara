package de.htwsaar.stl.questplugin.exploration.infrastructure.service;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.exploration.domain.model.StructureDiscovery;
import de.htwsaar.stl.questplugin.exploration.domain.model.StructureLocation;
import de.htwsaar.stl.questplugin.exploration.infrastructure.cache.PlayerDiscoveryCache;
import de.htwsaar.stl.questplugin.exploration.infrastructure.events.StructureDiscoveredEvent;
import de.htwsaar.stl.questplugin.playerdata.cache.PlayerDataCache;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ExplorationServiceImpl implements ExplorationService {

    private final PlayerDataCache playerDataCache;
    private final PlayerDiscoveryCache discoveryCache;
    private final EventBus eventBus;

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

        eventBus.post(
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
