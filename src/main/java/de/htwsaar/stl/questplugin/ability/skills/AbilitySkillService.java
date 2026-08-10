package de.htwsaar.stl.questplugin.ability.skills;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.ability.skills.model.SkillValue;
import de.htwsaar.stl.questplugin.ability.skills.model.SkillType;
import de.htwsaar.stl.questplugin.ability.service.AbilityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Random;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AbilitySkillService {

    private final AbilityService abilityService;
    private final AbilitySkillRegistry abilitySkillRegistry;
    private final Random random = new Random();

    public boolean rollDoubleDrop(UUID player, AbilityType abilityType) {
        int level = abilityService.getLevel(player, abilityType);

        return abilitySkillRegistry.highestApplicableSkill(abilityType, SkillType.DOUBLE_DROP_CHANCE, level)
                .map(p -> random.nextDouble() < p.value())
                .orElse(false);
    }

    public double getXpMultiplier(UUID player, AbilityType abilityType) {
        int level = abilityService.getLevel(player, abilityType);

        return abilitySkillRegistry.highestApplicableSkill(abilityType, SkillType.XP_MULTIPLIER, level)
                .map(SkillValue::value)
                .orElse(1.0);
    }
}