package de.htwsaar.stl.adventara.achievement.domain.service;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementOverview;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.PlayerAchievement;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface AchievementService {
    /** Returns a consistent display snapshot without changing unlocks or querying the database. */
    AchievementOverview overview(UUID playerId);

    /** Returns whether the current load has been reconciled with buffered events. */
    boolean isReady(UUID playerId);

    /** Applies buffered events and evaluates definitions after a valid player-data load. */
    void completeLoad(UUID playerId);

    /**
     * Observes a canonical source fact. Facts received during loading are merged
     * by identity rather than counted as additional actions.
     */
    void observeSource(UUID playerId, AchievementRequirementType type, String target,
            String identity, int value);

    /** Updates affected definitions; only action statistics may receive an increment. */
    void requirementChanged(
            UUID playerId, AchievementRequirementType type, String target, boolean increment);

    PlayerAchievement unlockAchievement(UUID playerId, String achievementId);
    Optional<PlayerAchievement> getPlayerAchievement(UUID playerId, String achievementId);
    Collection<PlayerAchievement> getAllAchievements(UUID playerId);
    boolean checkRequirementsForAchievement(UUID playerId, String achievementId);

    /**
     * Atomically returns an existing or eligible first unlock. Unmet requirements
     * yield an empty result; failures in progress sources are propagated.
     */
    Optional<PlayerAchievement> tryUnlockAchievement(UUID playerId, String achievementId);

    int getProgress(UUID playerId, String achievementId);
}
