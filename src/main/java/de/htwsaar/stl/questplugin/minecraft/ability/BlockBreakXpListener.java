package de.htwsaar.stl.questplugin.minecraft.ability;

import de.htwsaar.stl.questplugin.ability.model.XpSource;
import de.htwsaar.stl.questplugin.ability.service.AbilityService;
import de.htwsaar.stl.questplugin.minecraft.ability.tracker.BlockTrackerService;
import de.htwsaar.stl.questplugin.minecraft.mapper.BlockAbilityMapper;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlockBreakXpListener implements Listener {

    private final AbilityService abilityService;
    private final BlockTrackerService trackerService;
    private final BlockAbilityMapper mapper;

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

        mapper.resolve(event.getBlock().getType()).ifPresent(mapping -> {
            abilityService.addExperience(
                    event.getPlayer().getUniqueId(),
                    mapping.xp(),
                    mapping.type(),
                    XpSource.BLOCK_BREAK
            );
        });
    }
}