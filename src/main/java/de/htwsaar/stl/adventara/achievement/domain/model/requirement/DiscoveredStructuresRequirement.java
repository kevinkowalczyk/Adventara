package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

/** Requires a count of distinct structure discoveries across all structure types. */
public record DiscoveredStructuresRequirement(int requiredProgress)
        implements AchievementRequirement {

    public DiscoveredStructuresRequirement {
        if (requiredProgress <= 0) {
            throw new IllegalArgumentException("Required progress must be positive");
        }
    }

    @Override
    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(AchievementRequirementType.STRUCTURE_DISCOVERED,
                AchievementTarget.All.INSTANCE);
    }
}
