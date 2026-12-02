package io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement;

import java.util.Map;
import java.util.Objects;

/** Immutable source measurements for one player evaluation; contains no services or live state. */
public record AchievementContext(Map<AchievementProgressKey, Integer> measurements) {
    public AchievementContext {
        measurements = Map.copyOf(Objects.requireNonNull(measurements));
        if (measurements.values().stream().anyMatch(progress -> progress < 0)) {
            throw new IllegalArgumentException(
                    "Measured achievement progress must not be negative");
        }
    }

    /**
     * Returns an explicitly measured value, preserving the distinction from an unread source.
     *
     * @param key source and target whose progress was measured
     * @return nonnegative measured progress, including zero for an empty source
     * @throws IllegalArgumentException if this context has no measurement for the key
     */
    public int progress(AchievementProgressKey key) {
        Integer progress = measurements.get(Objects.requireNonNull(key));
        if (progress == null) {
            throw new IllegalArgumentException("Missing achievement measurement: " + key);
        }
        return progress;
    }
}
