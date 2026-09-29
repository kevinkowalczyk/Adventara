package de.htwsaar.stl.adventara.skills.bukkit.registries.damage;

import de.htwsaar.stl.adventara.quest.domain.progress.mapping.BlockBreakMapping;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

public interface BlockDamageHandler {

    boolean supports(Player player, BlockBreakMapping mapping);

    void handle(Player player, Block block, BlockBreakMapping mapping);

}