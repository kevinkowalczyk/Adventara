package de.htwsaar.stl.questplugin.minecraft.listener;

import de.htwsaar.stl.questplugin.minecraft.tracker.block.BlockTrackerService;
import lombok.RequiredArgsConstructor;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BlockPlaceListener implements Listener {

    private final BlockTrackerService trackerService;

    private final Set<Material> blockedMaterials = Set.of(
            // Crops
            Material.WHEAT,
            Material.WHEAT_SEEDS,
            Material.CARROT,
            Material.POTATO,
            Material.BEETROOT,
            Material.BEETROOT_SEEDS,

            // Nether crops
            Material.NETHER_WART
    );

    @EventHandler(priority = EventPriority.NORMAL)
    public void onBlockPlaced(BlockPlaceEvent event) {
        if (event.isCancelled()) {
            return;
        }

        Chunk chunk = event.getBlock().getChunk();
        Block block = event.getBlock();

        UUID worldId = event.getBlock().getWorld().getUID();

        if (blockedMaterials.contains(block.getType())) {
            return;
        }

        trackerService.addBlock(
                worldId,
                chunk.getX(),
                chunk.getZ(),
                block.getX(),
                block.getY(),
                block.getZ()
        );
    }
}