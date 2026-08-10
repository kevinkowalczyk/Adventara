package de.htwsaar.stl.questplugin.minecraft.ability.skills;

import de.htwsaar.stl.questplugin.ability.skills.model.SkillType;
import de.htwsaar.stl.questplugin.minecraft.ability.skills.effects.SkillEffect;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class SkillEffectRegistry {

    private final Map<SkillType, SkillEffect> effects;

    // Spring injects all Classes implementing SkillEffect
    public SkillEffectRegistry(List<SkillEffect> skillEffects) {
        this.effects = skillEffects.stream()
                .collect(Collectors.toMap(
                        SkillEffect::type,
                        Function.identity()
                ));
    }

    public Optional<SkillEffect> getEffect(SkillType skillType) {
        return Optional.ofNullable(effects.get(skillType));
    }
}