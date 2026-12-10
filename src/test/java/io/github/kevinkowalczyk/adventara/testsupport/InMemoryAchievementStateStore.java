package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementStateStore;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementPlayerState;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/** Coordinated in-memory player state with dirty-mark recording. */
public final class InMemoryAchievementStateStore implements AchievementStateStore {
    private final Map<UUID, AchievementPlayerState> players = new HashMap<>();
    private final Map<UUID, Integer> dirty = new HashMap<>();

    @Override
    public synchronized <T> T withPlayer(UUID player, Function<AchievementPlayerState, T> action) {
        return action.apply(players.computeIfAbsent(player, ignored -> new AchievementPlayerState()));
    }

    @Override
    public synchronized void markDirty(UUID player) { dirty.merge(player, 1, Integer::sum); }

    public int dirtyMarks(UUID player) { return dirty.getOrDefault(player, 0); }
}
