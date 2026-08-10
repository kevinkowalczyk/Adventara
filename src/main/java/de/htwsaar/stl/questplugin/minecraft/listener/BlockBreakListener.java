package de.htwsaar.stl.questplugin.minecraft.listener;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.ability.service.AbilityService;
import de.htwsaar.stl.questplugin.events.progress.BlockBrokenEvent;
import de.htwsaar.stl.questplugin.minecraft.ability.blockbreak.BlockBreakHandlerRegistry;
import de.htwsaar.stl.questplugin.minecraft.mapper.BlockMapper;
import de.htwsaar.stl.questplugin.minecraft.tracker.BlockTrackerService;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlockBreakListener implements Listener {

    private final BlockTrackerService trackerService;
    private final BlockBreakHandlerRegistry handlerRegistry;
    private final BlockMapper mapper;
    private final EventBus eventBus;

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBlockBreak(BlockBreakEvent event) {
        if (event.isCancelled()) {
            return;
        }

        Chunk chunk = event.getBlock().getChunk();
        Block block = event.getBlock();

        if (trackerService.removeBlock(chunk.getX(), chunk.getZ(), block.getX(),  block.getY(), block.getZ())) {
            return;
        }

        Player player = event.getPlayer();

        mapper.resolve(block.getType()).ifPresent(mapping -> {
                    handlerRegistry.handle(
                            player, block, mapping
                    );

                    eventBus.post(new BlockBrokenEvent(
                            player.getUniqueId(),
                            mapping.questTargetType(),
                            mapping.abilityGain())
                    );
                }
        );
    }
}