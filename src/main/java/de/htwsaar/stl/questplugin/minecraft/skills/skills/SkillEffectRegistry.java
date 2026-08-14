package de.htwsaar.stl.questplugin.minecraft.skills.skills;

import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;
import de.htwsaar.stl.questplugin.minecraft.skills.skills.effects.SkillEffect;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class SkillEffectRegistry {

    private final Map<AbilityType, SkillEffect> effects;

    // Spring injects all Classes implementing SkillEffect
    public SkillEffectRegistry(List<SkillEffect> skillEffects) {
        this.effects = skillEffects.stream()
                .collect(Collectors.toMap(
                        SkillEffect::type,
                        Function.identity()
                ));
    }

    public Optional<SkillEffect> getEffect(AbilityType abilityType) {
        return Optional.ofNullable(effects.get(abilityType));
    }
}