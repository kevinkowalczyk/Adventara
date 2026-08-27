package de.htwsaar.stl.questplugin.minecraft.skills.registries.damage.Mining;

import de.htwsaar.stl.questplugin.minecraft.listener.BlockBreakEventPublisher;
import de.htwsaar.stl.questplugin.minecraft.mapper.records.BlockBreakMapping;
import de.htwsaar.stl.questplugin.minecraft.skills.registries.damage.BlockDamageHandler;
import de.htwsaar.stl.questplugin.skills.domain.ability.ActiveEffectService;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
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
    public boolean supports(Player player, BlockBreakMapping mapping) {
        return mapping.abilityGain()
                .map(gain -> gain.skillType() == SkillType.MINING)
                .orElse(false)
                && activeEffectService.isActive(player.getUniqueId(), AbilityType.SUPER_BREAKER);
    }

    @Override
    public void handle(Player player, Block block, BlockBreakMapping mapping) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        eventPublisher.publish(player, block);
        block.breakNaturally(tool);
    }
}
