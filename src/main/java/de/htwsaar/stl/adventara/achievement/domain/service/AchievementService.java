package de.htwsaar.stl.adventara.achievement.domain.service;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementOverview;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import de.htwsaar.stl.adventara.achievement.domain.model.PlayerAchievement;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface AchievementService {
    AchievementOverview overview(UUID player);
    boolean isReady(UUID player);
    void completeLoad(UUID player);
    void observeSource(UUID player, AchievementRequirementType type,
                       String target, String identity, int value);
    void requirementChanged(UUID player, AchievementRequirementType type,
                            String target, boolean increment);



    PlayerAchievement unlockAchievement(UUID player, String achievementId);
    Optional<PlayerAchievement> getPlayerAchievement(UUID player, String achievementId);
    Collection<PlayerAchievement> getAllAchievements(UUID player);
    boolean checkRequirementsForAchievement(UUID player, String achievementId);
    Optional<PlayerAchievement> tryUnlockAchievement(UUID player, String achievementId);
    int getProgress(UUID player, String achievementId);
}
