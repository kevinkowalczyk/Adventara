package io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition;

import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;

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
                candidate.skillType() == this.skill && candidate.abilityLevel() >= this.level);
    }
}
