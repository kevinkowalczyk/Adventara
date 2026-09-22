package de.htwsaar.stl.questplugin.quest.model.requirement;

import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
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
                candidate.getSkillType() == skill && candidate.getAbilityLevel() >= level);
    }
}
