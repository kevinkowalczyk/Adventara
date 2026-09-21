package de.htwsaar.stl.questplugin.exploration.bukkit;

import de.htwsaar.stl.questplugin.exploration.domain.model.StructureLocation;
import de.htwsaar.stl.questplugin.exploration.infrastructure.cache.StructureCache;
import de.htwsaar.stl.questplugin.exploration.infrastructure.service.ExplorationService;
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
                .getStructures(worldId, chunk.getX(), chunk.getZ());

        UUID playerId = event.getPlayer().getUniqueId();

        locations.stream()
                .filter(structure -> structure.contains(
                        destination.getX(),
                        destination.getY(),
                        destination.getZ()
                ))
                .forEach(structure -> explorationService.discover(
                        playerId,
                        worldId,
                        structure
                ));
    }

}
