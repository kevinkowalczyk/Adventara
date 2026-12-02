package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.block.mining;

import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityCheckQuery;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.block.BlockBreakHandler;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillExperienceReward;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MiningBlockHandler implements BlockBreakHandler {

    private final AbilityCheckQuery abilities;


    @Override
    public boolean supports(SkillExperienceReward reward) {
        return reward.skillType() == SkillType.MINING;
    }

    @Override
    public void handle(Player player, Block block, SkillExperienceReward reward) {
        if (abilities.rollChance(player.getUniqueId(), SkillType.MINING, AbilityType.DOUBLE_DROP_CHANCE)) {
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
