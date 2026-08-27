package de.htwsaar.stl.questplugin.minecraft.skills.registries.damage;

import de.htwsaar.stl.questplugin.minecraft.mapper.records.BlockBreakMapping;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

public interface BlockDamageHandler {

    boolean supports(Player player, BlockBreakMapping mapping);

    void handle(Player player, Block block, BlockBreakMapping mapping);

}