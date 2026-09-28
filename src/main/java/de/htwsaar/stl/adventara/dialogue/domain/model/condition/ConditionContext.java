package de.htwsaar.stl.adventara.dialogue.domain.model.condition;

import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;

import java.util.Map;
import java.util.Objects;

public record ConditionContext(
        Map<String, QuestStatus> questStatuses,
        Map<SkillType, Integer> skillLevels
) {
    public ConditionContext {
        questStatuses = Map.copyOf(Objects.requireNonNull(questStatuses));
        skillLevels = Map.copyOf(Objects.requireNonNull(skillLevels));
    }
}
