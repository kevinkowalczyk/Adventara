package de.htwsaar.stl.questplugin.achievement.service;

import de.htwsaar.stl.questplugin.achievement.model.AchievementType;
import de.htwsaar.stl.questplugin.achievement.model.PlayerAchievement;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/**
 * Service responsible for managing player achievements.
 *
 * <p>Provides methods for retrieving achievement progress,
 * checking requirements, and unlocking achievements.</p>
 */
public interface AchievementService {

    /**
     * Returns the current progress of the given achievement for the player.
     *
     * @param player the player's unique identifier
     * @param achievementType the achievement to retrieve progress for
     * @return the current progress
     */
    int getProgress(UUID player, AchievementType achievementType);

    /**
     * Unlocks the given achievement for the player.
     *
     * <p>If the achievement is already unlocked, the existing
     * achievement may be returned.</p>
     *
     * @param player the player's unique identifier
     * @param achievementType the achievement to unlock
     * @return the unlocked or existing player achievement
     */
    PlayerAchievement unlockAchievement(UUID player, AchievementType achievementType);

    /**
     * Returns the player's unlocked achievement, if available.
     *
     * @param player the player's unique identifier
     * @param achievementType the achievement to retrieve
     * @return the player's achievement, or an empty optional if it is not unlocked
     */
    Optional<PlayerAchievement> getAchievement(UUID player, AchievementType achievementType);

    /**
     * Returns all achievements unlocked by the player.
     *
     * @param player the player's unique identifier
     * @return all unlocked achievements of the player
     */
    Collection<PlayerAchievement> getAllAchievements(UUID player);

    /**
     * Checks whether the player has fulfilled the requirements
     * for the given achievement.
     *
     * @param player the player's unique identifier
     * @param achievementType the achievement to check
     * @return {@code true} if the requirements are fulfilled, otherwise {@code false}
     */
    boolean checkRequirementsForAchievement(UUID player, AchievementType achievementType);

    /**
     * Attempts to unlock the given achievement for the player.
     *
     * <p>The achievement is only unlocked if its requirements are fulfilled
     * and it has not already been unlocked.</p>
     *
     * @param player the player's unique identifier
     * @param achievementType the achievement to unlock
     * @return the unlocked or existing achievement, or an empty optional
     *         if the requirements are not fulfilled
     */
    Optional<PlayerAchievement> tryUnlockAchievement(UUID player, AchievementType achievementType);
}