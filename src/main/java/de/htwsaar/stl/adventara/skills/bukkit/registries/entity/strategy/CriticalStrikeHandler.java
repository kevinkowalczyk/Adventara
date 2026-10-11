package de.htwsaar.stl.adventara.skills.bukkit.registries.entity.strategy;

import de.htwsaar.stl.adventara.skills.application.port.inbound.AbilityCheckQuery;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.adventara.skills.bukkit.registries.entity.DamageFeedbackService;
import de.htwsaar.stl.adventara.skills.bukkit.registries.entity.model.DamageContext;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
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