package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.block;

import io.github.kevinkowalczyk.adventara.bukkit.listener.BlockBreakHook;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.BlockSkillRewardQuery;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

/** Runs the skill handlers for blocks that have a skill reward. */
@Component
@RequiredArgsConstructor
public class BlockBreakHandlerRegistry implements BlockBreakHook {

    private final List<BlockBreakHandler> handlers;
    private final BlockSkillRewardQuery rewards;

    @Override
    public void beforeRecording(Player player, Block block, BlockSource source) {
        rewards.resolve(source).ifPresent(reward -> handlers.stream()
                .filter(handler -> handler.supports(reward))
                .forEach(handler -> handler.handle(player, block, reward)));
    }
}
