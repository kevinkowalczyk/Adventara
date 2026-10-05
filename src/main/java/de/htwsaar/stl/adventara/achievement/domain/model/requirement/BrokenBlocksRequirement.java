package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

/** Requires a cumulative count of eligible block breaks across all block targets. */
public record BrokenBlocksRequirement(int requiredProgress)
        implements AchievementRequirement {

    public BrokenBlocksRequirement {
        if (requiredProgress <= 0) {
            throw new IllegalArgumentException("Required progress must be positive");
        }
    }

    @Override
    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(AchievementRequirementType.BLOCK_BROKEN,
                AchievementTarget.All.INSTANCE);
    }
}
