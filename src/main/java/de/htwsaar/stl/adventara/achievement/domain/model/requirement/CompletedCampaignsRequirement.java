package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

/** Requires a count of distinct completed campaigns. */
public record CompletedCampaignsRequirement(int requiredProgress)
        implements AchievementRequirement {

    public CompletedCampaignsRequirement {
        if (requiredProgress <= 0) {
            throw new IllegalArgumentException("Required progress must be positive");
        }
    }

    @Override
    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(AchievementRequirementType.CAMPAIGN_COMPLETED,
                AchievementTarget.All.INSTANCE);
    }
}
