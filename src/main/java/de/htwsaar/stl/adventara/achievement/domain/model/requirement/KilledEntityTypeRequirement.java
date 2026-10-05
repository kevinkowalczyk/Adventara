package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

import java.util.Objects;

/** Requires a cumulative count of eligible kills of one entity classification. */
public record KilledEntityTypeRequirement(AchievementTarget.Entity entity, int requiredProgress)
        implements AchievementRequirement {

    public KilledEntityTypeRequirement {
        Objects.requireNonNull(entity);
        if (requiredProgress <= 0) {
            throw new IllegalArgumentException("Required progress must be positive");
        }
    }

    @Override
    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(AchievementRequirementType.ENTITY_KILLED,
                entity);
    }
}
