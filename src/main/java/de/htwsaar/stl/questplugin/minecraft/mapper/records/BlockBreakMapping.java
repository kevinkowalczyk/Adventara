package de.htwsaar.stl.questplugin.minecraft.mapper.records;

import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;

import java.util.Optional;

public record BlockBreakMapping(Optional<AbilityGain> abilityGain, Optional<QuestTargetType> questTargetType) {

    public record AbilityGain(SkillType skillType, int xp) {}

}