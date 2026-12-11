package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.ChunkTracking;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlockTrackerListener implements Listener {

    private final ChunkTracking chunkTracking;

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        Chunk chunk = event.getChunk();

        chunkTracking.chunkLoaded(
                WorldId.of(chunk.getWorld().getUID()),
                chunk.getX(),
                chunk.getZ(),
                event.isNewChunk()
        );
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onChunkUnload(ChunkUnloadEvent event) {
        Chunk chunk = event.getChunk();

        chunkTracking.chunkUnloaded(
                WorldId.of(chunk.getWorld().getUID()),
                chunk.getX(),
                chunk.getZ()
        );
    }
}
