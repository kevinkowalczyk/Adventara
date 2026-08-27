package de.htwsaar.stl.questplugin.achievement.service;

import de.htwsaar.stl.questplugin.achievement.model.AchievementType;
import de.htwsaar.stl.questplugin.achievement.model.PlayerAchievement;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface AchievementService {


    PlayerAchievement unlockAchievement(UUID player, AchievementType achievementType);
    Optional<PlayerAchievement> getPlayerAchievement(UUID player, AchievementType achievementType);
    Collection<PlayerAchievement> getAllAchievements(UUID player);
    boolean checkRequirementsForAchievement(UUID player, AchievementType achievementType);
    Optional<PlayerAchievement> tryUnlockAchievement(UUID player, AchievementType achievementType);
    int getProgress(UUID player, AchievementType achievementType);
}
