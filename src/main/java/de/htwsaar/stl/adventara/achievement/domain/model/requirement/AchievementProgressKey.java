package de.htwsaar.stl.adventara.achievement.domain.model.requirement;

import java.util.Objects;

/** Source measurement shared by requirements with different thresholds. Never persisted. */
public record AchievementProgressKey(AchievementRequirementType type, AchievementTarget target) {

    public AchievementProgressKey {
        Objects.requireNonNull(type);
        Objects.requireNonNull(target);
        if (!type.accepts(target)) {
            throw new IllegalArgumentException("Target does not belong to " + type + ": " + target);
        }
    }

    public boolean supportsAggregate() {
        return target != AchievementTarget.All.INSTANCE
                && type.accepts(AchievementTarget.All.INSTANCE);
    }

    /**
     * Returns the aggregate measurement for source types that support totals.
     *
     * @return key measuring all eligible targets of the same source
     * @throws IllegalArgumentException if this source has no aggregate, such as skill or category
     */
    /**
     * Returns the aggregate measurement for source types that support totals.
     *
     * @return key measuring all eligible targets of the same source
     * @throws IllegalArgumentException if this source has no aggregate, such as skill or category
     */
    public AchievementProgressKey aggregate() {
        return new AchievementProgressKey(type, AchievementTarget.All.INSTANCE);
    }
}
