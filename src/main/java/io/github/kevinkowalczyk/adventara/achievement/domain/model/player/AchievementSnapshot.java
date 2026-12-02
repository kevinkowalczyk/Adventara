package io.github.kevinkowalczyk.adventara.achievement.domain.model.player;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import java.time.Instant;
import java.util.Map;

/** A consistent immutable snapshot of persisted achievement state. */
public record AchievementSnapshot(
        Map<String, Instant> unlocks,
        Map<AchievementStatisticKey, Long> statistics
) {

    public AchievementSnapshot {
        unlocks = Map.copyOf(unlocks);
        statistics = Map.copyOf(statistics);
    }

    public static AchievementSnapshot empty() {
        return new AchievementSnapshot(Map.of(), Map.of());
    }
}
