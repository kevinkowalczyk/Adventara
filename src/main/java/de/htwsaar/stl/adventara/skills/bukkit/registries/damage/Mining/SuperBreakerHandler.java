package de.htwsaar.stl.adventara.skills.bukkit.registries.damage.Mining;

import de.htwsaar.stl.adventara.bukkit.listener.BlockBreakEventPublisher;
import de.htwsaar.stl.adventara.skills.bukkit.registries.damage.BlockDamageHandler;
import de.htwsaar.stl.adventara.skills.domain.ability.ActiveEffectService;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillExperienceReward;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SuperBreakerHandler implements BlockDamageHandler {

    private final ActiveEffectService activeEffectService;
    private final BlockBreakEventPublisher eventPublisher;

    @Override
    public boolean supports(Player player, SkillExperienceReward reward) {
        return reward.skillType() == SkillType.MINING
                && activeEffectService.isActive(player.getUniqueId(), AbilityType.SUPER_BREAKER);
    }

    @Override
    public void handle(Player player, Block block, SkillExperienceReward reward) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        eventPublisher.publish(player, block);
        block.breakNaturally(tool);
    }
}
