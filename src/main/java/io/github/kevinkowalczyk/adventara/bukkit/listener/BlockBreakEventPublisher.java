package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.gameplay.application.port.inbound.GameplayActionRecorder;
import io.github.kevinkowalczyk.adventara.gameplay.bukkit.adapter.BukkitBlockSourceFactory;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BlockBreakEventPublisher {

    private final BukkitBlockSourceFactory sourceFactory;
    private final GameplayActionRecorder progress;

    /** Captures each synthetic block action immediately before its existing break operation. */
    public void publish(Player player, Block block) {
        publish(player, sourceFactory.capture(block.getType()));
    }

    /** Uses the original snapshot even if a regular break handler has changed the block. */
    public void publish(Player player, BlockSource source) {
        progress.recordBlockBreak(player.getUniqueId(), source);
    }
}
