package de.htwsaar.stl.questplugin.minecraft.listener;

import de.htwsaar.stl.questplugin.minecraft.mapper.BlockMapper;
import de.htwsaar.stl.questplugin.minecraft.skills.registries.damage.BlockDamageHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDamageEvent;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlockDamageListener implements Listener {

    private final BlockDamageHandlerRegistry handlerRegistry;
    private final BlockMapper mapper;

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockDamageEvent(BlockDamageEvent event) {
        Player player = event.getPlayer();
        Block damagedBlock = event.getBlock();

        mapper.resolve(damagedBlock.getType()).ifPresent(mapping -> {
                    handlerRegistry.handle(
                            player, damagedBlock, mapping
                    );
                }
        );
    }
}