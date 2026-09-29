package de.htwsaar.stl.adventara.dialogue.domain.model.condition;

import de.htwsaar.stl.adventara.skills.domain.model.SkillType;

import java.util.Objects;

public record SkillCondition(SkillType skill, int level) implements Condition {

    public SkillCondition {
        Objects.requireNonNull(skill);
        if (level < 1) {
            throw new IllegalArgumentException("level must be positive");
        }
    }

    @Override
    public boolean isMet(ConditionContext context) {
        return context.skills().stream().anyMatch(candidate ->
                candidate.getSkillType() == this.skill && candidate.getAbilityLevel() >= this.level);
    }
}
