package io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement;

import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import java.util.Objects;

/** Groups immutable achievement conditions measured from skill progress. */
public final class SkillRequirements {

    private SkillRequirements() {
    }

    /** Requires the current level of one skill to reach a threshold. */
    public record Level(SkillType skill, int requiredProgress) implements AchievementRequirement {

        public Level {
            Objects.requireNonNull(skill);
            if (requiredProgress <= 0) {
                throw new IllegalArgumentException("Required progress must be positive");
            }
        }

        @Override
        public AchievementProgressKey progressKey() {
            return new AchievementProgressKey(AchievementRequirementType.SKILL_LEVEL,
                    new AchievementTarget.Skill(skill));
        }
    }
}
