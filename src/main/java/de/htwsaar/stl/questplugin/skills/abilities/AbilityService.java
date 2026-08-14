package de.htwsaar.stl.questplugin.skills.abilities;

import de.htwsaar.stl.questplugin.skills.model.SkillType;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Random;

@Service
@RequiredArgsConstructor
public class AbilityService {

    private final AbilityRegistry abilityRegistry;
    private final Random random = new Random();

    public boolean rollDoubleDrop(SkillType skillType, int level) {

        return abilityRegistry.highestApplicableAbility(skillType, AbilityType.DOUBLE_DROP_CHANCE, level)
                .map(p -> random.nextDouble() < p.value())
                .orElse(false);
    }

    public double getXpMultiplier(SkillType skillType, int level) {
        return abilityRegistry.highestApplicableAbility(skillType, AbilityType.XP_MULTIPLIER, level)
                .map(AbilityValue::value)
                .orElse(1.0);
    }

    public boolean fellWholeTree(SkillType skillType, int level) {
        return abilityRegistry.highestApplicableAbility(skillType, AbilityType.TREE_FELLER, level)
                .map(p -> random.nextDouble() < p.value())
                .orElse(false);
    }
}