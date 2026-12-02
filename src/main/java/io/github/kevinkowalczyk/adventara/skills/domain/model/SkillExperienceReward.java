package io.github.kevinkowalczyk.adventara.skills.domain.model;

import java.util.Objects;

/** A skill and its positive, unscaled experience reward for one gameplay action. */
public record SkillExperienceReward(SkillType skillType, int xp) {

    public SkillExperienceReward {
        Objects.requireNonNull(skillType, "skillType");
        if (xp <= 0) {
            throw new IllegalArgumentException("Skill experience reward must be positive");
        }
    }
}
