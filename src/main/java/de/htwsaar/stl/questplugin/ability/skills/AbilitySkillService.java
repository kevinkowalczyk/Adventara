package de.htwsaar.stl.questplugin.ability.skills;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.skills.model.SkillValue;
import de.htwsaar.stl.questplugin.ability.skills.model.SkillType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Random;

@Service
@RequiredArgsConstructor
public class AbilitySkillService {

    private final AbilitySkillRegistry abilitySkillRegistry;
    private final Random random = new Random();

    public boolean rollDoubleDrop(AbilityType abilityType, int level) {

        return abilitySkillRegistry.highestApplicableSkill(abilityType, SkillType.DOUBLE_DROP_CHANCE, level)
                .map(p -> random.nextDouble() < p.value())
                .orElse(false);
    }

    public double getXpMultiplier(AbilityType abilityType, int level) {
        return abilitySkillRegistry.highestApplicableSkill(abilityType, SkillType.XP_MULTIPLIER, level)
                .map(SkillValue::value)
                .orElse(1.0);
    }

    public boolean fellWholeTree(AbilityType abilityType, int level) {
        return abilitySkillRegistry.highestApplicableSkill(abilityType, SkillType.TREE_FELLER, level)
                .map(p -> random.nextDouble() < p.value())
                .orElse(false);
    }
}