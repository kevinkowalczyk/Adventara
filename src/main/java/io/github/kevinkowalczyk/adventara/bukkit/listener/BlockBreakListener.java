package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.shared.domain.model.WorldId;
import io.github.kevinkowalczyk.adventara.blocktracker.application.port.inbound.PlacedBlockRecorder;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPlacementStatus;
import io.github.kevinkowalczyk.adventara.blocktracker.domain.BlockPosition;
import io.github.kevinkowalczyk.adventara.debug.CorrelationContext;
import io.github.kevinkowalczyk.adventara.debug.CorrelationScope;
import io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter.BukkitBlockSourceFactory;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.BlockSkillRewardQuery;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.block.BlockBreakHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlockBreakListener implements Listener {

    private final BlockBreakEventPublisher blockBreakEventPublisher;
    private final PlacedBlockRecorder placedBlocks;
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

            BlockPlacementStatus previousStatus = placedBlocks.broken(new BlockPosition(
                    WorldId.of(block.getWorld().getUID()), block.getX(), block.getY(), block.getZ()));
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
