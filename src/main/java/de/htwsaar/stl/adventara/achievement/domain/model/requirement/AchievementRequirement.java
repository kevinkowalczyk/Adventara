package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

import java.util.Objects;
import lombok.Value;

/** Immutable validated measurement and threshold. */
@Value
public class AchievementRequirement {
    AchievementRequirementType type;
    AchievementTarget target;
    int amount;

    public AchievementRequirement(AchievementRequirementType type, int amount) {
        this(type, AchievementTarget.All.INSTANCE, amount);
    }

    public AchievementRequirement(
            AchievementRequirementType type, AchievementTarget target, int amount) {
        this.type = Objects.requireNonNull(type);
        this.target = Objects.requireNonNull(target);
        if (!type.accepts(target)) {
            throw new IllegalArgumentException("Target does not belong to " + type + ": " + target);
        }
        if (amount <= 0 || (target instanceof AchievementTarget.QuestId
                || target instanceof AchievementTarget.CampaignId) && amount != 1) {
            throw new IllegalArgumentException("Invalid threshold for " + target + ": " + amount);
        }
        this.amount = amount;
    }

    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(type, target);
    }
}
