package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.PlacedBlockRecorder;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlockPlaceListener implements Listener {

    private final PlacedBlockRecorder placedBlocks;

    @EventHandler(priority = EventPriority.NORMAL)
    public void onBlockPlaced(BlockPlaceEvent event) {
        if (event.isCancelled()) {
            return;
        }

        Block block = event.getBlock();

        if (CropMaterials.contains(block.getType())) {
            return;
        }

        placedBlocks.placed(new BlockPosition(
                WorldId.of(block.getWorld().getUID()), block.getX(), block.getY(), block.getZ()));
    }
}
