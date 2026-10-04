package de.htwsaar.stl.adventara.bukkit.listener;

import de.htwsaar.stl.adventara.blocktracker.bukkit.BlockTrackerService;
import de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PistonMoveListener implements Listener {

    private record BlockMove(
            UUID worldId,

            int oldChunkX,
            int oldChunkZ,
            int oldX,
            int oldY,
            int oldZ,

            int newChunkX,
            int newChunkZ,
            int newX,
            int newY,
            int newZ) {}

    private final BlockTrackerService blockTrackerService;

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

    private boolean tryMoveBlocks(
            Collection<Block> blocks,
            BlockFace direction) {
        List<BlockMove> moves = new ArrayList<>();

        for (Block block : blocks) {
            Block destination = block.getRelative(direction);

            UUID worldId = block.getWorld().getUID();

            Chunk oldChunk = block.getChunk();
            Chunk newChunk = destination.getChunk();

            BlockPlacementStatus placementStatus = blockTrackerService.getPlacementStatus(
                    worldId,
                    oldChunk.getX(),
                    oldChunk.getZ(),
                    block.getX(),
                    block.getY(),
                    block.getZ()
            );
            // Defer the whole movement until every source marker is known.
            if (placementStatus == BlockPlacementStatus.UNKNOWN) {
                return false;
            }
            if (placementStatus == BlockPlacementStatus.NATURAL) {
                continue;
            }

            moves.add(new BlockMove(
                    worldId,
                    oldChunk.getX(),
                    oldChunk.getZ(),
                    block.getX(),
                    block.getY(),
                    block.getZ(),
                    newChunk.getX(),
                    newChunk.getZ(),
                    destination.getX(),
                    destination.getY(),
                    destination.getZ()
            ));
        }

        for (BlockMove move : moves) {
            blockTrackerService.removeBlock(
                    move.worldId(),
                    move.oldChunkX(),
                    move.oldChunkZ(),
                    move.oldX(),
                    move.oldY(),
                    move.oldZ()
            );
        }

        for (BlockMove move : moves) {
            blockTrackerService.addBlock(
                    move.worldId(),
                    move.newChunkX(),
                    move.newChunkZ(),
                    move.newX(),
                    move.newY(),
                    move.newZ()
            );
        }
        return true;
    }
}
