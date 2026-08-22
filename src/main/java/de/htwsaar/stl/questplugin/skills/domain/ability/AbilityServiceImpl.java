package de.htwsaar.stl.questplugin.skills.domain.ability;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class AbilityServiceImpl implements AbilityService {

    private final AbilityRegistry abilityRegistry;
    private final Random random = new Random();

    @Override
    public boolean rollDoubleDrop(SkillType skillType, int level) {
        return abilityRegistry.highestApplicableAbility(skillType, AbilityType.DOUBLE_DROP_CHANCE, level)
                .map(p -> random.nextDouble() < p.value())
                .orElse(false);
    }

    @Override
    public double getXpMultiplier(SkillType skillType, int level) {
        return abilityRegistry.highestApplicableAbility(skillType, AbilityType.XP_MULTIPLIER, level)
                .map(AbilityValue::value)
                .orElse(1.0);
    }

    @Override
    public boolean fellWholeTree(SkillType skillType, int level) {
        return abilityRegistry.highestApplicableAbility(skillType, AbilityType.TREE_FELLER, level)
                .map(p -> random.nextDouble() < p.value())
                .orElse(false);
    }

    @Override
    public Optional<AbilityValue> getAbilityValue(SkillType skillType, AbilityType abilityType, int level) {
        return abilityRegistry.highestApplicableAbility(skillType, abilityType, level);
    }
}