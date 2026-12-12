package io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementStateStore;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementPlayerState;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementSnapshot;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import org.springframework.stereotype.Component;

/** Coordinates all mutable achievement state access for each player across region threads. */
@Component
public final class AchievementCache implements AchievementStateStore {

    /**
     * Persistent values of one cached player, copied for a save.
     *
     * @param player owner of the values
     * @param snapshot unlocks and statistics at the time of the copy
     */
    public record CachedAchievements(UUID player, AchievementSnapshot snapshot) {
    }

    private final Map<UUID, AchievementPlayerState> players = new ConcurrentHashMap<>();
    private static final int COORDINATION_LOCK_COUNT = 64;

    private final Object[] locks = new Object[COORDINATION_LOCK_COUNT];

    private final PlayerDataCache playerData;

    public AchievementCache(PlayerDataCache playerData) {
        this.playerData = playerData;
        Arrays.setAll(locks, ignored -> new Object());
    }

    @Override
    public void markDirty(UUID playerId) {
        playerData.markDirty(playerId);
    }

    /** Serializes each playerId's transitions, snapshots, replacement and removal. */
    @Override
    public <T> T withPlayer(UUID playerId, Function<AchievementPlayerState, T> action) {
        synchronized (lock(playerId)) {
            return action.apply(
                    players.computeIfAbsent(playerId, ignored -> new AchievementPlayerState()));
        }
    }

    private Object lock(UUID playerId) {
        return locks[Math.floorMod(playerId.hashCode(), locks.length)];
    }

    /**
     * Copies the player's persistent values under the same coordination boundary.
     *
     * @param playerId owner of the cached state
     * @return immutable unlock and action-counter snapshot, excluding transient load observations
     */
    public AchievementSnapshot snapshot(UUID playerId) {
        return withPlayer(playerId, AchievementPlayerState::snapshot);
    }

    /**
     * Publishes loaded persistent values while retaining buffered session input.
     *
     * @param playerId owner of the values
     * @param snapshot immutable persistent values prepared for the current load session
     */
    public void replace(UUID playerId, AchievementSnapshot snapshot) {
        withPlayer(playerId, state -> {
            state.replace(snapshot);
            return null;
        });
    }

    /**
     * Copies the persistent values of every cached player that has published or changed data.
     *
     * <p>An entry is created as soon as a load starts or input arrives, so an entry that is neither ready
     * nor dirty may still hold no published data. It is skipped, so no placeholder is saved over stored
     * achievements. Pending inputs of such an entry are not persistent and are not copied.</p>
     *
     * @return one immutable snapshot per eligible player, each taken under that player's coordination boundary
     */
    public List<CachedAchievements> getAllCached() {
        List<CachedAchievements> cached = new ArrayList<>();
        for (UUID playerId : players.keySet()) {
            synchronized (lock(playerId)) {
                AchievementPlayerState state = players.get(playerId);
                if (state != null && (state.ready() || playerData.isDirty(playerId))) {
                    cached.add(new CachedAchievements(playerId, state.snapshot()));
                }
            }
        }
        return List.copyOf(cached);
    }

    /**
     * Removes the current cached state under its coordination boundary.
     *
     * @param playerId owner of the cache entry to remove
     */
    public void remove(UUID playerId) {
        synchronized (lock(playerId)) {
            players.remove(playerId);
        }
    }
}
