package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

/** Requires a cumulative count of eligible entity kills across all entity targets. */
public record KilledEntitiesRequirement(int requiredProgress)
        implements AchievementRequirement {

    public KilledEntitiesRequirement {
        if (requiredProgress <= 0) {
            throw new IllegalArgumentException("Required progress must be positive");
        }
    }

    @Override
    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(AchievementRequirementType.ENTITY_KILLED,
                AchievementTarget.All.INSTANCE);
    }
}
