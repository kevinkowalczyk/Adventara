package de.htwsaar.stl.adventara.skills.bukkit.registries.damage;

import de.htwsaar.stl.adventara.quest.domain.progress.mapping.BlockBreakMapping;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class BlockDamageHandlerRegistry {

    private final List<BlockDamageHandler> handlers;

    public void handle(Player player, Block block, BlockBreakMapping mapping) {
        handlers.stream()
                .filter(handler -> handler.supports(player, mapping))
                .forEach(handler -> handler.handle(player, block, mapping));
    }
}