package io.github.kevinkowalczyk.adventara.achievement.infrastructure.cache;

import io.github.kevinkowalczyk.adventara.achievement.application.port.outbound.AchievementStateStore;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementSnapshot;
import java.util.UUID;

/** Coordinates all mutable achievement state access for each player across region threads. */
public interface AchievementCache extends AchievementStateStore {
    /**
     * Copies the player's persistent values under the same coordination boundary.
     *
     * @param playerId owner of the cached state
     * @return immutable unlock and action-counter snapshot, excluding transient load observations
     */
    AchievementSnapshot snapshot(UUID playerId);

    /**
     * Publishes loaded persistent values while retaining buffered session input.
     *
     * @param playerId owner of the values
     * @param snapshot immutable persistent values prepared for the current load session
     */
    void replace(UUID playerId, AchievementSnapshot snapshot);

    /**
     * Removes the current cached state under its coordination boundary.
     *
     * @param playerId owner of the cache entry to remove
     */
    void remove(UUID playerId);
}
