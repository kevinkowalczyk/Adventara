package io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.strategy;

import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.AbilityCheckQuery;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.DamageFeedbackService;
import io.github.kevinkowalczyk.adventara.skills.bukkit.registries.entity.model.DamageContext;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LifestealEffect implements DamageEffect {

    private final AbilityCheckQuery abilities;

    private final DamageFeedbackService feedbackService;

    @Override
    public boolean supports(Player player, DamageContext context) {
        return true;
    }

    @Override
    public void apply(Player player, DamageContext context) {
        if (!abilities.rollChance(player.getUniqueId(), SkillType.COMBAT, AbilityType.LIFE_STEAL)) {
            return;
        }

        // 20% Lifesteal
        double heal = context.getDamage() * 0.20;

        double oldHealth = player.getHealth();
        double maxHealth = player.getAttribute(Attribute.MAX_HEALTH).getValue();

        double newHealth = Math.min(
                maxHealth,
                oldHealth + heal
        );

        player.setHealth(newHealth);

        double actualHeal = newHealth - oldHealth;

        if (actualHeal <= 0) {
            return;
        }

        feedbackService.heal(player, context, actualHeal);
    }
}