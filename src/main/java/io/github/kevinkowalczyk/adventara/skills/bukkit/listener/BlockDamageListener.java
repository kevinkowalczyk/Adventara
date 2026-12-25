package io.github.kevinkowalczyk.adventara.skills.bukkit.listener;

import io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter.BukkitBlockSourceFactory;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.BlockSkillRewardQuery;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.damage.BlockDamageHandlerRegistry;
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
    private final BukkitBlockSourceFactory sourceFactory;
    private final BlockSkillRewardQuery skillRewards;

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockDamageEvent(BlockDamageEvent event) {
        Player player = event.getPlayer();
        Block damagedBlock = event.getBlock();

        var source = sourceFactory.capture(damagedBlock.getType());
        skillRewards.resolve(source).ifPresent(reward ->
                handlerRegistry.handle(player, damagedBlock, reward));
    }
}
