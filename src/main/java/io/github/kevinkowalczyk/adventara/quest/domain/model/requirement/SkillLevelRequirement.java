package io.github.kevinkowalczyk.adventara.quest.domain.model.requirement;

import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Objects;

public record SkillLevelRequirement(SkillType skill, int level) implements Requirement {

    public SkillLevelRequirement {
        Objects.requireNonNull(skill);
        if (level < 1) {
            throw new IllegalArgumentException("level must be positive");
        }
    }

    @Override
    public boolean isMet(RequirementContext context) {
        return context.skills().stream().anyMatch(candidate ->
                candidate.skillType() == skill && candidate.abilityLevel() >= level);
    }
}
