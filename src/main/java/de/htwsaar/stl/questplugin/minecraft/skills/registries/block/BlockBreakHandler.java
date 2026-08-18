package de.htwsaar.stl.questplugin.minecraft.skills.registries.block;

import de.htwsaar.stl.questplugin.minecraft.mapper.records.BlockBreakMapping;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

public interface BlockBreakHandler {

    boolean supports(BlockBreakMapping mapping);

    void handle(Player player, Block block, BlockBreakMapping mapping);

}