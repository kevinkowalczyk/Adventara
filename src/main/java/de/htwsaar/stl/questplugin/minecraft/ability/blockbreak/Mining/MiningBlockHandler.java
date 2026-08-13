package de.htwsaar.stl.questplugin.minecraft.ability.blockbreak.Mining;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.service.AbilityService;
import de.htwsaar.stl.questplugin.ability.skills.AbilitySkillService;
import de.htwsaar.stl.questplugin.minecraft.ability.blockbreak.BlockBreakHandler;
import de.htwsaar.stl.questplugin.minecraft.mapper.records.BlockBreakMapping;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MiningBlockHandler implements BlockBreakHandler {

    private final AbilitySkillService skillService;
    private final AbilityService abilityService;

    @Override
    public boolean supports(BlockBreakMapping mapping) {
        return mapping.abilityGain()
                .map(gain -> gain.abilityType() == AbilityType.MINING)
                .orElse(false);
    }

    @Override
    public void handle(Player player, Block block, BlockBreakMapping mapping) {
        int playerLevel = abilityService.getLevel(player.getUniqueId(), AbilityType.MINING);

        if (skillService.rollDoubleDrop(AbilityType.MINING, playerLevel)) {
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