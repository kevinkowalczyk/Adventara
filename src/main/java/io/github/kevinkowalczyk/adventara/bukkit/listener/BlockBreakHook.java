package io.github.kevinkowalczyk.adventara.bukkit.listener;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/** Lets a feature act on a natural block before its break is recorded as gameplay progress. */
public interface BlockBreakHook {

    /**
     * Runs on the block's region thread; the hook may change the block.
     *
     * @param source the block as it was before any hook ran
     */
    void beforeRecording(Player player, Block block, BlockSource source);
}
