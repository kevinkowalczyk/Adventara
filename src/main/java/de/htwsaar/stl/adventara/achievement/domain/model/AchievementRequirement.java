package de.htwsaar.stl.adventara.achievement.domain.model;

import java.util.Objects;
import lombok.Value;

/** Target identifies the measured source; thresholds never form part of a statistic key. */
@Value
public class AchievementRequirement {
    AchievementRequirementType type;
    String target;
    int amount;

    public AchievementRequirement(AchievementRequirementType type, int amount) {
        this(type, "*", amount);
    }

    public AchievementRequirement(AchievementRequirementType type, String target, int amount) {
        this.type = Objects.requireNonNull(type);
        this.target = Objects.requireNonNull(target);
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        this.amount = amount;
    }
}
