package de.htwsaar.stl.adventara.skills.bukkit.registries.block.Mining;

import de.htwsaar.stl.adventara.skills.bukkit.registries.block.BlockBreakHandler;
import de.htwsaar.stl.adventara.skills.domain.ability.AbilityService;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillExperienceReward;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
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
    public boolean supports(SkillExperienceReward reward) {
        return reward.skillType() == SkillType.MINING;
    }

    @Override
    public void handle(Player player, Block block, SkillExperienceReward reward) {
        int playerLevel = skillProgressionService.getLevel(player.getUniqueId(), SkillType.MINING);

        if (abilityService.rollChance(SkillType.MINING, AbilityType.DOUBLE_DROP_CHANCE, playerLevel)) {
            increaseDrops(player, block);
        }
    }

    /** Adds the extra drops granted by the successful double-drop roll. */
    private void increaseDrops(Player player, Block block) {
        ItemStack tool = player.getInventory().getItemInMainHand();

        block.getDrops(tool).forEach(item ->
            block.getWorld().dropItemNaturally(block.getLocation(), item)
        );
    }
}
