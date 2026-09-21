package de.htwsaar.stl.questplugin.minecraft.listener;

import de.htwsaar.stl.questplugin.minecraft.tracker.block.BlockTrackerService;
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
        moveBlocks(event.getBlocks(),  event.getDirection());
    }

    @EventHandler(ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        moveBlocks(event.getBlocks(), event.getDirection());
    }

    private void moveBlocks(
            Collection<Block> blocks,
            BlockFace direction) {
        List<BlockMove> moves = new ArrayList<>();

        for (Block block : blocks) {
            Block destination = block.getRelative(direction);

            UUID worldId = block.getWorld().getUID();

            Chunk oldChunk = block.getChunk();
            Chunk newChunk = destination.getChunk();

            if (!blockTrackerService.isPlacedBlock(
                    worldId,
                    oldChunk.getX(),
                    oldChunk.getZ(),
                    block.getX(),
                    block.getY(),
                    block.getZ()
            )) {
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
    }
}