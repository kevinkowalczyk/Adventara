package de.htwsaar.stl.questplugin.minecraft.skills.passive;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.minecraft.skills.passive.effects.AbilityEffect;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class AbilityEffectRegistry {

    private final Map<AbilityType, AbilityEffect> effects;

    // Spring injects all Classes implementing SkillEffect
    public AbilityEffectRegistry(List<AbilityEffect> abilityEffects) {
        this.effects = abilityEffects.stream()
                .collect(Collectors.toMap(
                        AbilityEffect::type,
                        Function.identity()
                ));
    }

    public Optional<AbilityEffect> getEffect(AbilityType abilityType) {
        return Optional.ofNullable(effects.get(abilityType));
    }
}