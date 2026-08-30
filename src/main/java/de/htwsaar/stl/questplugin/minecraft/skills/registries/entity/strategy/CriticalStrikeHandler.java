package de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.strategy;

import de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.DamageFeedbackService;
import de.htwsaar.stl.questplugin.minecraft.skills.registries.entity.model.DamageContext;
import de.htwsaar.stl.questplugin.skills.domain.ability.AbilityService;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.domain.progression.SkillProgressionService;
import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CriticalStrikeHandler implements DamageModifier {

    private final SkillProgressionService skillProgressionService;
    private final AbilityService abilityService;
    private final DamageFeedbackService feedbackService;

    @Override
    public boolean supports(Player player, DamageContext context) {
        return true;
    }

    @Override
    public void modify(Player player, DamageContext context) {

        int level = skillProgressionService.getLevel(player.getUniqueId(), SkillType.COMBAT);

        if (!abilityService.rollCriticalDamage(SkillType.COMBAT, level)) {
            return;
        }

        double multiplier = abilityService.getCriticalDamage(SkillType.COMBAT, level);

        context.multiplyDamage(multiplier);
        context.setCritical(true);

        feedbackService.criticalHit(player, context);
    }
}