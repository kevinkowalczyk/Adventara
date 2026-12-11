package io.github.kevinkowalczyk.adventara.exploration.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.exploration.application.port.inbound.StructureDiscoveryRecorder;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.springframework.stereotype.Component;

/** Passes block-changing movement to the discovery use case with plain coordinates. */
@Component
@RequiredArgsConstructor
public class PlayerMoveListener implements Listener {
    private final StructureDiscoveryRecorder discoveries;

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (!event.hasChangedBlock()) {
            return;
        }
        Location destination = event.getTo();
        Chunk chunk = destination.getChunk();
        discoveries.recordPosition(
                event.getPlayer().getUniqueId(),
                WorldId.of(destination.getWorld().getUID()),
                chunk.getX(),
                chunk.getZ(),
                destination.getX(),
                destination.getY(),
                destination.getZ());
    }
}
