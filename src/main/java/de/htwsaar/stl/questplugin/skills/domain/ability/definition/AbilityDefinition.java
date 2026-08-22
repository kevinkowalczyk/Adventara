package de.htwsaar.stl.questplugin.skills.domain.ability.definition;

import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.domain.ability.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;

import java.util.NavigableMap;

public record AbilityDefinition(SkillType skill,
                                AbilityType ability,
                                NavigableMap<Integer, AbilityValue> levels) {
}