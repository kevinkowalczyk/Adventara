package io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementStateStore;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementPlayerState;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementSnapshot;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import org.springframework.stereotype.Component;

/** Coordinates all mutable achievement state access for each player across region threads. */
@Component
public final class AchievementCache implements AchievementStateStore {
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
