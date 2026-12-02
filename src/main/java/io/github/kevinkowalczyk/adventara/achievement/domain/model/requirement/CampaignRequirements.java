package io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement;

import java.util.Objects;

/** Groups immutable achievement conditions measured from campaign progress. */
public final class CampaignRequirements {

    private CampaignRequirements() {
    }

    /** Requires a count of distinct completed campaigns. */
    public record Completed(int requiredProgress) implements AchievementRequirement {

        public Completed {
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

    /** Requires completion of one configured campaign. */
    public record SpecificCampaign(AchievementTarget.CampaignId campaign)
            implements AchievementRequirement {

        public SpecificCampaign {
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
}
