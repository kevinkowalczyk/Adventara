package de.htwsaar.stl.adventara.achievement.domain.service;

import de.htwsaar.stl.adventara.achievement.domain.model.player.PlayerAchievement;
import de.htwsaar.stl.adventara.achievement.domain.model.presentation.AchievementOverview;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockSource;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/**
 * Coordinates achievement progress and first unlocks atomically per player across region threads.
 */
public interface AchievementService {
    /**
     * Builds a consistent display snapshot without database access or unlock side effects.
     *
     * @param playerId owner of the snapshot
     * @return current definitions and progress, or a loading/failed snapshot before reconciliation
     * @throws RuntimeException if a canonical progress source cannot be read
     */
    AchievementOverview overview(UUID playerId);

    /**
     * Checks whether the current load has been reconciled with buffered input.
     *
     * @param playerId player whose cache readiness is checked
     * @return true after successful reconciliation of the current session
     */
    boolean isReady(UUID playerId);

    /**
     * Reconciles buffered actions and source observations, then evaluates all definitions.
     * The caller must guard this short operation with the current player-load session token.
     *
     * @param playerId player whose source caches were successfully loaded
     * @throws RuntimeException if a canonical progress source cannot be read
     */
    void completeLoad(UUID playerId);

    /**
     * Records a canonical source fact. During loading, distinct identities are unioned with the
     * loaded source and levels use the greatest observed value; ready sessions reread their source.
     *
     * @param playerId player whose source changed
     * @param key typed source measurement affected by the fact
     * @param identity stable canonical identity, such as a quest ID or world/type/structure key
     * @param value observed level, or one for a distinct completed/discovered identity
     * @throws IllegalArgumentException if the key is an action source, the identity is blank,
     *         or the value is negative
     * @throws RuntimeException if a canonical progress source cannot be read
     */
    void observeSource(UUID playerId, AchievementProgressKey key, String identity, int value);

    /**
     * Records one eligible block action, its exact source and all captured tags atomically.
     * The total block counter increases once even when several tags match.
     *
     * @param playerId player responsible for the action
     * @param source immutable block key and tag memberships captured before removal
     */
    void recordBlockAction(UUID playerId, BlockSource source);

    /**
     * Increments an eligible action counter and its aggregate exactly once; buffers while loading.
     * Callers must supply only actions accepted by the existing gameplay publisher.
     *
     * @param playerId player who performed the action
     * @param statistic typed block or entity counter to increment
     * @throws RuntimeException if an affected canonical progress source cannot be read
     */
    void recordAction(UUID playerId, AchievementStatisticKey statistic);

    /**
     * Reevaluates definitions affected by a canonical source change without counting an action.
     *
     * @param playerId player whose canonical source changed
     * @param key typed source measurement to reevaluate, including its valid aggregate
     * @throws RuntimeException if a canonical progress source cannot be read
     */
    void sourceChanged(UUID playerId, AchievementProgressKey key);

    /**
     * Atomically returns an existing unlock or creates the eligible first unlock and its event.
     * Historical stored IDs remain readable even when their definitions have been removed.
     *
     * @param playerId player receiving the achievement
     * @param achievementId stable configured or already stored achievement ID
     * @return unlock with the original first-unlock timestamp
     * @throws IllegalArgumentException if an unstored achievement ID has no definition
     * @throws IllegalStateException if loading, prerequisites, or progress prevent a new unlock
     * @throws RuntimeException if a canonical progress source cannot be read
     */
    PlayerAchievement unlockAchievement(UUID playerId, String achievementId);

    /**
     * Looks up a stored unlock, including historical IDs absent from the current catalogue.
     *
     * @param playerId owner of the unlock
     * @param achievementId stable achievement ID to look up
     * @return stored unlock, or empty when the player has not unlocked this ID
     */
    Optional<PlayerAchievement> getPlayerAchievement(UUID playerId, String achievementId);

    /**
     * Reads the player's immutable collection of current and historical unlocks.
     *
     * @param playerId owner of the unlocks
     * @return all cached unlocks without resolving current definitions
     */
    Collection<PlayerAchievement> getAllAchievements(UUID playerId);

    /**
     * Checks readiness, prerequisites, and canonical progress without changing unlock state.
     *
     * @param playerId player whose eligibility is checked
     * @param achievementId stable ID of a configured achievement
     * @return true when all conditions for a new unlock are satisfied
     * @throws IllegalArgumentException if the achievement ID has no definition
     * @throws RuntimeException if a canonical progress source cannot be read
     */
    boolean checkRequirementsForAchievement(UUID playerId, String achievementId);

    /**
     * Atomically obtains an existing or eligible first unlock; unmet conditions yield empty.
     * Progress-source failures propagate rather than being treated as unmet conditions.
     *
     * @param playerId player receiving the achievement
     * @param achievementId stable configured or already stored achievement ID
     * @return original unlock, new first unlock, or empty while the player is ineligible
     * @throws IllegalArgumentException if an unstored achievement ID has no definition
     * @throws RuntimeException if a canonical progress source cannot be read
     */
    Optional<PlayerAchievement> tryUnlockAchievement(UUID playerId, String achievementId);

    /**
     * Reads progress in the requirement's units without clamping it to its threshold.
     *
     * @param playerId player whose progress is measured
     * @param achievementId stable ID of a configured achievement
     * @return nonnegative progress, saturated at Integer.MAX_VALUE for cumulative counters
     * @throws IllegalArgumentException if the achievement ID has no definition
     * @throws RuntimeException if a canonical progress source cannot be read
     */
    int getProgress(UUID playerId, String achievementId);
}
