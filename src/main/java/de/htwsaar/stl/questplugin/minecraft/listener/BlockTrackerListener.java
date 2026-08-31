package de.htwsaar.stl.questplugin.minecraft.listener;

import de.htwsaar.stl.questplugin.minecraft.tracker.block.BlockTrackerService;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlockTrackerListener implements Listener {

    private final BlockTrackerService blockTrackerService;

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        if (event.isNewChunk()) {
            return; // fresh chunk, nothing saved in it
        }

        Chunk chunk = event.getChunk();

        blockTrackerService.loadChunk(
                chunk.getWorld().getUID(),
                chunk.getX(),
                chunk.getZ()
        );
    }

    @EventHandler
    public void onChunkUnload(ChunkUnloadEvent event) {
        Chunk chunk = event.getChunk();

        blockTrackerService.unloadChunk(
                chunk.getWorld().getUID(),
                chunk.getX(),
                chunk.getZ()
        );
    }
}