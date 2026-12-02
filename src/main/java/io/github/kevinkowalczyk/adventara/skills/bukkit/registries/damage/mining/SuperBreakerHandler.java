package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.damage.mining;

import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityCheckQuery;
import io.github.kevinkowalczyk.adventara.bukkit.listener.BlockBreakEventPublisher;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.damage.BlockDamageHandler;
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
public class SuperBreakerHandler implements BlockDamageHandler {

    private final AbilityCheckQuery abilities;

    private final BlockBreakEventPublisher eventPublisher;

    @Override
    public boolean supports(Player player, SkillExperienceReward reward) {
        return reward.skillType() == SkillType.MINING
                && abilities.isActive(player.getUniqueId(), AbilityType.SUPER_BREAKER);
    }

    @Override
    public void handle(Player player, Block block, SkillExperienceReward reward) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        eventPublisher.publish(player, block);
        block.breakNaturally(tool);
    }
}
