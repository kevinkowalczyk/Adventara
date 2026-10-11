package de.htwsaar.stl.adventara.achievement.infrastructure.cache;

import de.htwsaar.stl.adventara.achievement.domain.model.player.AchievementPlayerState;
import de.htwsaar.stl.adventara.achievement.domain.model.player.AchievementSnapshot;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import org.springframework.stereotype.Component;

@Component
public class AchievementCacheImpl implements AchievementCache {
    private final Map<UUID, AchievementPlayerState> players = new ConcurrentHashMap<>();
    private static final int COORDINATION_LOCK_COUNT = 64;

    private final Object[] locks = new Object[COORDINATION_LOCK_COUNT];

    public AchievementCacheImpl() {
        Arrays.setAll(locks, ignored -> new Object());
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

    @Override
    public AchievementSnapshot snapshot(UUID playerId) {
        return withPlayer(playerId, AchievementPlayerState::snapshot);
    }

    @Override
    public void replace(UUID playerId, AchievementSnapshot snapshot) {
        withPlayer(playerId, state -> {
            state.replace(snapshot);
            return null;
        });
    }

    @Override
    public void remove(UUID playerId) {
        synchronized (lock(playerId)) {
            players.remove(playerId);
        }
    }
}
