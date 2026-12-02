package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.strategy;

import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityCheckQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityValue;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.DamageFeedbackService;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.model.DamageContext;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CriticalStrikeHandler implements DamageModifier {

    private final AbilityCheckQuery abilities;

    private final DamageFeedbackService feedbackService;

    @Override
    public boolean supports(Player player, DamageContext context) {
        return true;
    }

    @Override
    public void modify(Player player, DamageContext context) {
        if (!abilities.rollChance(
                player.getUniqueId(), SkillType.COMBAT, AbilityType.CRITICAL_CHANCE)) {
            return;
        }
        double multiplier = abilities
                .valueOf(player.getUniqueId(), SkillType.COMBAT, AbilityType.CRITICAL_DAMAGE)
                .map(AbilityValue::value)
                .orElse(1.0);

        context.multiplyDamage(multiplier);
        context.setCritical(true);

        feedbackService.criticalHit(player, context);
    }
}