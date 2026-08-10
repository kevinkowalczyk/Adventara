package de.htwsaar.stl.questplugin.minecraft.ability.blockbreak;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.skills.AbilitySkillService;
import de.htwsaar.stl.questplugin.minecraft.mapper.records.BlockBreakMapping;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WoodcuttingBlockHandler implements BlockBreakHandler {

    private final AbilitySkillService skillService;

    @Override
    public boolean supports(BlockBreakMapping mapping) {
        return mapping.abilityGain()
                .map(gain -> gain.abilityType() == AbilityType.WOODCUTTING)
                .orElse(false);
    }

    @Override
    public void handle(Player player, Block block, BlockBreakMapping mapping) {
        if (skillService.rollDoubleDrop(player.getUniqueId(), AbilityType.MINING)) {
            increaseDrops(player, block);
        }
    }

    private void increaseDrops(Player player, Block block) {
        ItemStack tool = player.getInventory().getItemInMainHand();

        block.getDrops(tool).forEach(item ->
                block.getWorld().dropItemNaturally(block.getLocation(), item)
        );
    }
}