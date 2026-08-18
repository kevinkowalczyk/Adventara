package de.htwsaar.stl.questplugin.skills.abilities;

import de.htwsaar.stl.questplugin.skills.model.SkillType;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;

import java.util.Optional;

public interface AbilityService {

    boolean rollDoubleDrop(SkillType skillType, int level);

    double getXpMultiplier(SkillType skillType, int level);

    boolean fellWholeTree(SkillType skillType, int level);

    Optional<AbilityValue> getAbilityValue(SkillType skillType, AbilityType abilityType, int level);

}