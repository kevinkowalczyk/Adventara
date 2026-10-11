package de.htwsaar.stl.adventara.bukkit.listener;

import de.htwsaar.stl.adventara.blocktracker.bukkit.BlockTrackerService;
import de.htwsaar.stl.adventara.blocktracker.domain.BlockPlacementStatus;
import de.htwsaar.stl.adventara.debug.CorrelationContext;
import de.htwsaar.stl.adventara.debug.CorrelationScope;
import de.htwsaar.stl.adventara.gameplay.bukkit.adapter.BukkitBlockSourceFactory;
import de.htwsaar.stl.adventara.skills.application.port.inbound.BlockSkillRewardQuery;
import de.htwsaar.stl.adventara.skills.bukkit.registries.block.BlockBreakHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BlockBreakListener implements Listener {

    private final BlockBreakEventPublisher blockBreakEventPublisher;
    private final BlockTrackerService trackerService;
    private final BlockBreakHandlerRegistry handlerRegistry;
    private final BukkitBlockSourceFactory sourceFactory;
    private final BlockSkillRewardQuery skillRewards;

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        try (CorrelationScope ignored = CorrelationContext.open()) {
            Block block = event.getBlock();

            if (CropMaterials.contains(block.getType()) && !isFullyGrown(block)) {
                return;
            }

            Chunk chunk = block.getChunk();
            UUID worldId = chunk.getWorld().getUID();

            BlockPlacementStatus previousStatus = trackerService.removeBlock(
                    worldId, chunk.getX(), chunk.getZ(), block.getX(), block.getY(), block.getZ());
            if (previousStatus != BlockPlacementStatus.NATURAL) {
                return;
            }

            Player player = event.getPlayer();

            var source = sourceFactory.capture(block.getType());
            skillRewards.resolve(source).ifPresent(reward ->
                    handlerRegistry.handle(player, block, reward));
            blockBreakEventPublisher.publish(player, source);
        }
    }

    /** Reads crop maturity before any block-changing skill handler is invoked. */
    private boolean isFullyGrown(Block block) {
        if (!(block.getBlockData() instanceof Ageable ageable)) {
            return false;
        }

        return ageable.getAge() == ageable.getMaximumAge();
    }
}
