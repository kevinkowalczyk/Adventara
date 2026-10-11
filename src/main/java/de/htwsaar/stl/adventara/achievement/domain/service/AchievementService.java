package de.htwsaar.stl.adventara.achievement.domain.service;

import de.htwsaar.stl.adventara.achievement.domain.model.presentation.AchievementOverview;
import de.htwsaar.stl.adventara.achievement.domain.model.progress.AchievementStatisticKey;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import de.htwsaar.stl.adventara.gameplay.domain.model.BlockSource;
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
}
