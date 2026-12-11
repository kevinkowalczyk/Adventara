package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.block.woodcutting;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.PlacedBlockQuery;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import io.github.kevinkowalczyk.adventara.bukkit.listener.BlockBreakEventPublisher;
import lombok.RequiredArgsConstructor;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@RequiredArgsConstructor
public class TreeFellingService {

    private final BlockBreakEventPublisher blockBreakPublisher;
    private final PlacedBlockQuery placedBlocks;

    public void fellTree(Player player, Block startBlock) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        WorldId worldId = WorldId.of(startBlock.getWorld().getUID());

        Set<Block> visited = new HashSet<>();
        Queue<Block> queue = new ArrayDeque<>();

        queue.add(startBlock);
        visited.add(startBlock);

        int maxBlocks = 50; // Safety limit

        List<Block> blocksToBreak = new ArrayList<>();

        while (!queue.isEmpty() && blocksToBreak.size() < maxBlocks) {
            Block current = queue.poll();

            // Break the block if it isn't the initial trigger (or include it)
            if (current != startBlock) {
                BlockPosition position = new BlockPosition(
                        worldId, current.getX(), current.getY(), current.getZ());

                if (placedBlocks.statusAt(position) != BlockPlacementStatus.NATURAL) {
                    continue;
                }

                blocksToBreak.add(current);
            }

            // Check neighboring blocks (3x3x3 area around current block)
            for (int x = -1; x <= 1; x++) {
                for (int y = 0; y <= 1; y++) { // Usually look up and sideways
                    for (int z = -1; z <= 1; z++) {
                        Block relative = current.getRelative(x, y, z);

                        if (!relative.getWorld().isChunkLoaded(
                                relative.getX() >> 4,
                                relative.getZ() >> 4)) {
                            continue;
                        }

                        if (Tag.LOGS.isTagged(relative.getType()) && !visited.contains(relative)) {
                            visited.add(relative);
                            queue.add(relative);
                        }
                    }
                }
            }
        }

        for (Block block : blocksToBreak) {
            blockBreakPublisher.publish(player, block);
            block.breakNaturally(tool);
        }
    }
}