package de.htwsaar.stl.questplugin.minecraft.ability.blockbreak.Woodcutting;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.service.AbilityService;
import de.htwsaar.stl.questplugin.ability.skills.AbilitySkillService;
import de.htwsaar.stl.questplugin.minecraft.ability.blockbreak.BlockBreakHandler;
import de.htwsaar.stl.questplugin.minecraft.mapper.records.BlockBreakMapping;
import lombok.RequiredArgsConstructor;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
@RequiredArgsConstructor
public class WoodcuttingBlockHandler implements BlockBreakHandler {

    private final TreeFellingService treeFellingService;
    private final AbilitySkillService skillService;
    private final AbilityService abilityService;

    @Override
    public boolean supports(BlockBreakMapping mapping) {
        return mapping.abilityGain()
                .map(gain -> gain.abilityType() == AbilityType.WOODCUTTING)
                .orElse(false);
    }

    @Override
    public void handle(Player player, Block block, BlockBreakMapping mapping) {
        int playerLevel = abilityService.getLevel(player.getUniqueId(), AbilityType.WOODCUTTING);

        if (skillService.rollDoubleDrop(AbilityType.WOODCUTTING, playerLevel)) {
            increaseDrops(player, block);
        }

        if (skillService.fellWholeTree(AbilityType.WOODCUTTING, playerLevel)) {
            chopWholeTree(player, block);
        }
    }

    private void increaseDrops(Player player, Block block) {
        ItemStack tool  = player.getInventory().getItemInMainHand();

        block.getDrops(tool).forEach(item ->
                block.getWorld().dropItemNaturally(block.getLocation(), item)
        );
    }

    private void chopWholeTree(Player player, Block block) {
        ItemStack axe = player.getInventory().getItemInMainHand();

        if (!Tag.ITEMS_AXES.isTagged(axe.getType())) {
            return;
        }

        treeFellingService.fellTree(player, block);
    }
}