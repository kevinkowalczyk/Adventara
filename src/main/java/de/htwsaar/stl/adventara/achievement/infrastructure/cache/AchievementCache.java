package de.htwsaar.stl.adventara.achievement.infrastructure.cache;

import de.htwsaar.stl.adventara.achievement.domain.model.player.AchievementPlayerState;
import de.htwsaar.stl.adventara.achievement.domain.model.player.AchievementSnapshot;
import de.htwsaar.stl.adventara.achievement.domain.model.player.PlayerAchievement;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/** Coordinates all mutable achievement state access for each player across region threads. */
public interface AchievementCache {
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

    /**
     * Stores an unlock only if absent, preserving an existing first-unlock timestamp.
     *
     * @param achievement immutable unlock whose player and achievement ID identify the entry
     */
    void saveAchievement(PlayerAchievement achievement);

    /**
     * Looks up a cached unlock without consulting current definitions.
     *
     * @param playerId owner of the unlock
     * @param achievementId stable current or historical achievement ID
     * @return stored unlock or empty when no unlock is cached
     */
    Optional<PlayerAchievement> getPlayerAchievement(UUID playerId, String achievementId);

    /**
     * Copies all cached unlocks, including historical IDs missing from the active catalogue.
     *
     * @param playerId owner of the unlocks
     * @return immutable collection of cached unlock values
     */
    Collection<PlayerAchievement> getAllPlayerAchievements(UUID playerId);
}
