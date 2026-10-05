package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

import java.util.Objects;

/** Requires completion of one configured campaign. */
public record CompletedCampaignRequirement(AchievementTarget.CampaignId campaign)
        implements AchievementRequirement {

    public CompletedCampaignRequirement {
        Objects.requireNonNull(campaign);
    }

    @Override
    public int requiredProgress() {
        return 1;
    }

    @Override
    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(AchievementRequirementType.CAMPAIGN_COMPLETED,
                campaign);
    }
}
