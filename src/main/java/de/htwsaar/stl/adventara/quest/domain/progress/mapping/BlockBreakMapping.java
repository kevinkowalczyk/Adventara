package de.htwsaar.stl.adventara.quest.domain.progress.mapping;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;

import java.util.Optional;

public record BlockBreakMapping(Optional<AbilityGain> abilityGain, Optional<QuestTargetType> questTargetType) {

    public record AbilityGain(SkillType skillType, int xp) {}

}