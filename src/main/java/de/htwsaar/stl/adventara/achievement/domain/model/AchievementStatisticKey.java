package de.htwsaar.stl.adventara.achievement.domain.model;

import java.util.Objects;

/** Shared cumulative measurement, independent of any achievement ID or threshold. */
public record AchievementStatisticKey(AchievementRequirementType type, String target) {
    public AchievementStatisticKey {
        Objects.requireNonNull(type);
        Objects.requireNonNull(target);
    }
}
