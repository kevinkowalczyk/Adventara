package io.github.kevinkowalczyk.adventara.achievement.domain.model.progress;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementTarget;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.ActionStatisticTarget;
import java.util.Objects;

/** Persisted action counter, independent of achievement IDs and thresholds. */
public record AchievementStatisticKey(ActionStatisticType type, ActionStatisticTarget target) {

    public AchievementStatisticKey {
        Objects.requireNonNull(type);
        Objects.requireNonNull(target);
        if (!type.accepts(target)) {
            throw new IllegalArgumentException("Target does not belong to " + type + ": " + target);
        }
    }

    public AchievementProgressKey progressKey() {
        return new AchievementProgressKey(type.requirementType(), target);
    }

    public AchievementStatisticKey aggregate() {
        return new AchievementStatisticKey(type, AchievementTarget.All.INSTANCE);
    }
}
