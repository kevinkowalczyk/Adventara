package de.htwsaar.stl.adventara.achievement.domain.model;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/** Mutable only within AchievementCache.withPlayer's coordination boundary. */
public final class AchievementPlayerState {
    private final Map<String, Instant> unlocks = new HashMap<>();
    private final Map<AchievementStatisticKey, Long> statistics = new HashMap<>();

    public Map<String, Instant> unlocks() { return unlocks; }
    public Map<AchievementStatisticKey, Long> statistics() { return statistics; }
    public AchievementSnapshot snapshot() { return new AchievementSnapshot(unlocks, statistics); }
    public void replace(AchievementSnapshot snapshot) {
        unlocks.clear();
        unlocks.putAll(snapshot.unlocks());
        statistics.clear();
        statistics.putAll(snapshot.statistics());
    }
}
