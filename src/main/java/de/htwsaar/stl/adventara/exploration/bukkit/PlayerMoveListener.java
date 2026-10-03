package de.htwsaar.stl.adventara.exploration.bukkit;

import de.htwsaar.stl.adventara.exploration.domain.model.StructureLocation;
import de.htwsaar.stl.adventara.exploration.infrastructure.cache.StructureCache;
import de.htwsaar.stl.adventara.exploration.infrastructure.service.ExplorationService;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PlayerMoveListener implements Listener {

    private final ExplorationService explorationService;
    private final StructureCache structureCache;

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock()) {
            return;
        }

        Location destination = event.getTo();
        Chunk chunk = destination.getChunk();
        UUID worldId = destination.getWorld().getUID();

        Set<StructureLocation> locations = structureCache
                .getStructures(
                        worldId,
                        chunk.getX(),
                        chunk.getZ()
                );

        if (locations.isEmpty()) {
            return;
        }

        UUID playerId = event.getPlayer().getUniqueId();

        for (StructureLocation structure : locations) {
            if (structure.contains(destination.getX(), destination.getY(), destination.getZ())) {
                explorationService.discover(
                        playerId,
                        worldId,
                        structure
                );
            }
        }
    }

}
