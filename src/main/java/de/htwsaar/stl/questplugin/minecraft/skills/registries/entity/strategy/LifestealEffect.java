package de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.strategy;

import de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.DamageFeedbackService;
import de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.model.DamageContext;
import de.htwsaar.stl.questplugin.skills.domain.ability.AbilityService;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.domain.progression.SkillProgressionService;
import lombok.RequiredArgsConstructor;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LifestealEffect implements DamageEffect {

    private final SkillProgressionService skillProgressionService;
    private final AbilityService abilityService;
    private final DamageFeedbackService feedbackService;

    @Override
    public boolean supports(Player player, DamageContext context) {
        return true;
    }

    @Override
    public void apply(Player player, DamageContext context) {
        int level = skillProgressionService.getLevel(player.getUniqueId(), SkillType.COMBAT);

        if (!abilityService.rollLifesteal(SkillType.COMBAT, level)) {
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