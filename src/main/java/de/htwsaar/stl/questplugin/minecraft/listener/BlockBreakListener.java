package de.htwsaar.stl.questplugin.minecraft.listener;

import de.htwsaar.stl.questplugin.debug.CorrelationContext;
import de.htwsaar.stl.questplugin.debug.CorrelationScope;
import de.htwsaar.stl.questplugin.minecraft.skills.registries.block.BlockBreakHandlerRegistry;
import de.htwsaar.stl.questplugin.minecraft.mapper.BlockMapper;
import de.htwsaar.stl.questplugin.minecraft.tracker.block.BlockTrackerService;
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
    private final BlockMapper mapper;

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        try (CorrelationScope ignored = CorrelationContext.open()) {
            Block block = event.getBlock();

            if (CropMaterials.contains(block.getType()) && !isFullyGrown(block)) {
                return;
            }

            Chunk chunk = block.getChunk();
            UUID worldId = chunk.getWorld().getUID();

            if (trackerService.removeBlock(worldId, chunk.getX(), chunk.getZ(), block.getX(), block.getY(), block.getZ())) {
                return;
            }

            Player player = event.getPlayer();

            mapper.resolve(block.getType()).ifPresent(mapping -> {
                        handlerRegistry.handle(
                                player, block, mapping
                        );

                        blockBreakEventPublisher.publish(player, block);
                    }
            );
        }
    }

    private boolean isFullyGrown(Block block) {
        if (!(block.getBlockData() instanceof Ageable ageable)) {
            return false;
        }

        return ageable.getAge() == ageable.getMaximumAge();
    }
}
