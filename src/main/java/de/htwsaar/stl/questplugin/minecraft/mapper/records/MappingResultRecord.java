package de.htwsaar.stl.questplugin.minecraft.mapper.records;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;

public record MappingResultRecord(QuestTargetType target, AbilityType abilityType, int xp) {
}