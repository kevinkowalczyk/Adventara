package de.htwsaar.stl.questplugin.achievement.service;

import de.htwsaar.stl.questplugin.achievement.cache.AchievementCache;
import de.htwsaar.stl.questplugin.achievement.loader.AchievementLoader;
import de.htwsaar.stl.questplugin.achievement.model.Achievement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementType;
import de.htwsaar.stl.questplugin.achievement.model.PlayerAchievement;
import de.htwsaar.stl.questplugin.achievement.requirement.AchievementRequirementService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AchievementServiceImpl implements AchievementService {

    private final AchievementCache achievementCache;
    private final AchievementRequirementService requirementService;
    private final AchievementLoader achievementLoader;

    @Override
    public Optional<PlayerAchievement> getAchievement(UUID player, AchievementType achievementType) {
        return achievementCache.getAchievement(
                player,
                achievementType
        );
    }

    @Override
    public Collection<PlayerAchievement> getAllAchievements(UUID player) {
        return achievementCache.getAllAchievements(player);
    }

    @Override
    public boolean checkRequirementsForAchievement(UUID player, AchievementType achievementType) {
        Achievement achievement = achievementLoader
                .loadAchievement(achievementType)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No achievement found for type "
                                + achievementType
                ));

        return requirementService.isRequirementMet(
                player,
                achievement.getRequirement()
        );
    }

    @Override
    public Optional<PlayerAchievement> tryUnlockAchievement(UUID player, AchievementType achievementType) {
        Optional<PlayerAchievement> existing =
                achievementCache.getAchievement(player, achievementType
                );

        if (existing.isPresent()) {
            return existing;
        }

        if (!checkRequirementsForAchievement(player, achievementType)) {
            return Optional.empty();
        }

        return Optional.of(
                unlockAchievement(player, achievementType)
        );
    }

    @Override
    public int getProgress(UUID player, AchievementType achievementType) {
        Achievement achievement = achievementLoader
                .loadAchievement(achievementType)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No achievement found for type "
                                + achievementType
                ));

        return requirementService.getProgress(
                player,
                achievement.getRequirement()
        );
    }

    @Override
    public PlayerAchievement unlockAchievement(UUID player, AchievementType achievementType) {
        return achievementCache
                .getAchievement(
                        player,
                        achievementType
                )
                .orElseGet(() -> {

                    PlayerAchievement achievement =
                            new PlayerAchievement(
                                    player,
                                    achievementType,
                                    LocalDateTime.now()
                            );

                    achievementCache.saveAchievement(achievement);

                    return achievement;
                });
    }
}