package de.htwsaar.stl.questplugin.minecraft.skills.registries.block;

import de.htwsaar.stl.questplugin.minecraft.mapper.records.BlockBreakMapping;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class BlockBreakHandlerRegistry {

    private final List<BlockBreakHandler> handlers;

    public void handle(Player player, Block block, BlockBreakMapping mapping) {
        handlers.stream()
                .filter(handler -> handler.supports(mapping))
                .forEach(handler -> handler.handle(player, block, mapping));
    }
}