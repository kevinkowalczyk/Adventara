package de.htwsaar.stl.adventara.achievement.domain.model;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;

/** Mutable only within AchievementCache.withPlayer's coordination boundary. */
public final class AchievementPlayerState {
    private final Map<String, Instant> unlocks = new HashMap<>();
    private final Map<AchievementStatisticKey, Long> statistics = new HashMap<>();
    private final Queue<AchievementChange> pending = new ArrayDeque<>();
    // Only facts observed during an unfinished load; never a second persisted source.
    private final Map<AchievementStatisticKey, Map<String, Integer>> observations = new HashMap<>();
    private boolean ready;
    private boolean loadFailed;

    public Map<AchievementStatisticKey, Map<String, Integer>> observations() {
        return observations;
    }

    public boolean loadFailed() {
        return loadFailed;
    }

    public void setLoadFailed(boolean failed) {
        this.loadFailed = failed;
    }

    public boolean ready() {
        return ready;
    }

    public void setReady(boolean ready) {
        this.ready = ready;
    }

    public Queue<AchievementChange> pending() {
        return pending;
    }

    public Map<String, Instant> unlocks() {
        return unlocks;
    }

    public Map<AchievementStatisticKey, Long> statistics() {
        return statistics;
    }

    public AchievementSnapshot snapshot() {
        return new AchievementSnapshot(unlocks, statistics);
    }

    public void replace(AchievementSnapshot snapshot) {
        unlocks.clear();
        unlocks.putAll(snapshot.unlocks());
        statistics.clear();
        statistics.putAll(snapshot.statistics());
    }
}
