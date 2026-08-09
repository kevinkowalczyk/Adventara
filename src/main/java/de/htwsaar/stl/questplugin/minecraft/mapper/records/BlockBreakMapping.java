package de.htwsaar.stl.questplugin.minecraft.mapper.records;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;

import java.util.Optional;

public record BlockBreakMapping(Optional<AbilityGain> abilityGain, Optional<QuestTargetType> questTargetType) {

    public record AbilityGain(AbilityType abilityType, int xp) {}

}