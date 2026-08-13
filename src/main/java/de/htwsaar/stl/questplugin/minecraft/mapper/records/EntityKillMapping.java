package de.htwsaar.stl.questplugin.minecraft.mapper.records;

import de.htwsaar.stl.questplugin.ability.model.AbilityType;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;

import java.util.Optional;

public record EntityKillMapping(Optional<AbilityGain> abilityGain, Optional<QuestTargetType> questTargetType) {

    public record AbilityGain(AbilityType ability, int xp) {}

}