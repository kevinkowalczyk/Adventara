package de.htwsaar.stl.questplugin.skills.abilities.loader;

import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityType;
import de.htwsaar.stl.questplugin.skills.abilities.model.AbilityValue;
import de.htwsaar.stl.questplugin.skills.model.SkillType;

import java.util.NavigableMap;

public record AbilityDefinition(SkillType skill,
                                AbilityType ability,
                                NavigableMap<Integer, AbilityValue> levels) {
}