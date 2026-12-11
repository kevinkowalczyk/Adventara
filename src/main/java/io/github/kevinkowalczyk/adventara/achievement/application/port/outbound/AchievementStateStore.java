package io.github.kevinkowalczyk.adventara.achievement.application.port.outbound;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.player.AchievementPlayerState;
import java.util.UUID;
import java.util.function.Function;

/**
 * Coordinates all mutable achievement state access for each player across region threads.
 *
 * <p>The callback receives the live player state because the unlock queue, the ready flag and the
 * unlocks must change atomically under the player's coordination boundary.
 */
public interface AchievementStateStore {
    /**
     * Executes a short in-memory operation while holding this player's coordination boundary.
     * Mutable state must not escape the callback; blocking I/O must run outside this boundary.
     *
     * @param playerId owner of the state; an empty state is created when absent
     * @param action operation allowed to inspect or mutate the coordinated state
     * @param <T> result type of the operation
     * @return callback result
     */
    <T> T withPlayer(UUID playerId, Function<AchievementPlayerState, T> action);

    /**
     * Marks the player's achievement state as changed so the next player save persists it.
     *
     * @param playerId owner of the changed state
     */
    void markDirty(UUID playerId);
}
