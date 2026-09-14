package de.htwsaar.stl.questplugin.minecraft.listener;

import de.htwsaar.stl.questplugin.minecraft.tracker.block.BlockTrackerService;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BlockPlaceListener implements Listener {

    private final BlockTrackerService trackerService;

    @EventHandler(priority = EventPriority.NORMAL)
    public void onBlockPlaced(BlockPlaceEvent event) {
        if (event.isCancelled()) {
            return;
        }

        Chunk chunk = event.getBlock().getChunk();
        Block block = event.getBlock();

        UUID worldId = event.getBlock().getWorld().getUID();

        trackerService.addBlock(
                worldId,
                chunk.getX(),
                chunk.getZ(),
                block.getX(),
                block.getY(),
                block.getZ()
        );
    }
}