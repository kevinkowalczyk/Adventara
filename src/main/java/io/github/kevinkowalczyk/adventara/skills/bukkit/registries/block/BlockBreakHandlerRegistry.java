package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.block;

import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlockBreakHandlerRegistry {

    private final List<BlockBreakHandler> handlers;

    public void handle(Player player, Block block, SkillExperienceReward reward) {
        handlers.stream()
                .filter(handler -> handler.supports(reward))
                .forEach(handler -> handler.handle(player, block, reward));
    }
}
