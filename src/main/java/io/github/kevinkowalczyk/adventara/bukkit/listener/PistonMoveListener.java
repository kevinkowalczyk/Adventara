package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.PlacedBlockRecorder;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PistonMoveListener implements Listener {

    private final PlacedBlockRecorder placedBlocks;

    @EventHandler(ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        if (!tryMoveBlocks(event.getBlocks(), event.getDirection())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        if (!tryMoveBlocks(event.getBlocks(), event.getDirection())) {
            event.setCancelled(true);
        }
    }

    /** Returns false if the movement has to be deferred until the markers are known. */
    private boolean tryMoveBlocks(List<Block> blocks, BlockFace direction) {
        List<BlockPosition> sources = blocks.stream()
                .map(block -> new BlockPosition(
                        WorldId.of(block.getWorld().getUID()), block.getX(), block.getY(), block.getZ()))
                .toList();

        return placedBlocks.moved(sources, direction.getModX(), direction.getModY(), direction.getModZ());
    }
}
