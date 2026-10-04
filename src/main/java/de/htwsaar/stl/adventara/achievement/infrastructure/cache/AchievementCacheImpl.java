package de.htwsaar.stl.adventara.achievement.infrastructure.cache;

import de.htwsaar.stl.adventara.achievement.domain.model.*;
import org.springframework.stereotype.Component;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

@Component
public class AchievementCacheImpl implements AchievementCache {
    private final Map<UUID, AchievementPlayerState> players = new ConcurrentHashMap<>();
    private final Object[] locks = new Object[64];

    public AchievementCacheImpl() { Arrays.setAll(locks, ignored -> new Object()); }

    /** Serializes each player's transitions, snapshots, replacement and removal. */
    @Override
    public <T> T withPlayer(UUID player, Function<AchievementPlayerState, T> action) {
        synchronized (lock(player)) {
            return action.apply(players.computeIfAbsent(player, ignored -> new AchievementPlayerState()));
        }
    }

    private Object lock(UUID player) { return locks[Math.floorMod(player.hashCode(), locks.length)]; }

    @Override
    public void saveAchievement(PlayerAchievement achievement) {
        withPlayer(achievement.getPlayer(), state ->
                state.unlocks().putIfAbsent(achievement.getAchievementId(), achievement.getUnlockedAt()));
    }

    @Override
    public Optional<PlayerAchievement> getPlayerAchievement(UUID player, String id) {
        return withPlayer(player, state -> Optional.ofNullable(state.unlocks().get(id))
                .map(time -> new PlayerAchievement(player, id, time)));
    }

    @Override
    public Collection<PlayerAchievement> getAllPlayerAchievements(UUID player) {
        return withPlayer(player, state -> state.unlocks().entrySet().stream()
                .map(entry -> new PlayerAchievement(player, entry.getKey(), entry.getValue())).toList());
    }

    @Override public AchievementSnapshot snapshot(UUID player) { return withPlayer(player, AchievementPlayerState::snapshot); }
    @Override public void replace(UUID player, AchievementSnapshot snapshot) {
        withPlayer(player, state -> { state.replace(snapshot); return null; });
    }
    @Override public void remove(UUID player) { synchronized (lock(player)) { players.remove(player); } }
}
