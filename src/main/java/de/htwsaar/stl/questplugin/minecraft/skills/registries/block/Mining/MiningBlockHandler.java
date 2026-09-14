package de.htwsaar.stl.questplugin.minecraft.skills.registries.block.Mining;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.domain.progression.SkillProgressionService;
import de.htwsaar.stl.questplugin.skills.domain.ability.AbilityService;
import de.htwsaar.stl.questplugin.minecraft.skills.registries.block.BlockBreakHandler;
import de.htwsaar.stl.questplugin.minecraft.mapper.records.BlockBreakMapping;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MiningBlockHandler implements BlockBreakHandler {

    private final AbilityService abilityService;
    private final SkillProgressionService skillProgressionService;

    @Override
    public boolean supports(BlockBreakMapping mapping) {
        return mapping.abilityGain()
                .map(gain -> gain.skillType() == SkillType.MINING)
                .orElse(false);
    }

    @Override
    public void handle(Player player, Block block, BlockBreakMapping mapping) {
        int playerLevel = skillProgressionService.getLevel(player.getUniqueId(), SkillType.MINING);

        if (abilityService.rollChance(SkillType.MINING, AbilityType.DOUBLE_DROP_CHANCE, playerLevel)) {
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