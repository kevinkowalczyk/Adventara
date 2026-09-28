package de.htwsaar.stl.adventara.achievement.infrastructure.service;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementType;
import de.htwsaar.stl.adventara.achievement.domain.model.PlayerAchievement;
import de.htwsaar.stl.adventara.achievement.domain.service.AchievementService;
import de.htwsaar.stl.adventara.achievement.infrastructure.cache.AchievementCache;
import de.htwsaar.stl.adventara.achievement.infrastructure.registry.AchievementRegistry;
import de.htwsaar.stl.adventara.achievement.infrastructure.requirement.AchievementRequirementService;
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
    private final AchievementRegistry achievementRegistry;
    private final AchievementRequirementService achievementRequirementService;

    @Override
    public Optional<PlayerAchievement> getPlayerAchievement(UUID player, AchievementType achievementType) {

        return achievementCache.getPlayerAchievement(player, achievementType);
    }

    @Override
    public Collection<PlayerAchievement> getAllAchievements(UUID player) {

        return achievementCache.getAllPlayerAchievements(player);
    }

    @Override
    public boolean checkRequirementsForAchievement(UUID player, AchievementType achievementType) {

        Achievement achievement = achievementRegistry.getAchievement(achievementType)
                .orElseThrow(() -> new IllegalArgumentException("Achievement not found"));

        return achievementRequirementService.isRequirementMet(player, achievement.getRequirement());
    }

    @Override
    public PlayerAchievement unlockAchievement(UUID player, AchievementType achievementType) {

        Optional<PlayerAchievement> existingAchievement = getPlayerAchievement(player, achievementType);

        if (existingAchievement.isPresent()) {
            return existingAchievement.get();
        }

        if (!checkRequirementsForAchievement(player, achievementType)) {
            throw new IllegalStateException("Achievement requirement not met");
        }

        PlayerAchievement newPlayerAchievement = new PlayerAchievement(player, achievementType, LocalDateTime.now());

        achievementCache.saveAchievement(newPlayerAchievement);

        return newPlayerAchievement;
    }

    @Override
    public Optional<PlayerAchievement> tryUnlockAchievement(
            UUID player,
            AchievementType achievementType) {

        try {
            return Optional.of(unlockAchievement(player, achievementType));
        } catch (IllegalStateException e) {
            return Optional.empty();
        }
    }

    @Override
    public int getProgress(UUID player, AchievementType achievementType) {

        Achievement achievement = achievementRegistry.getAchievement(achievementType)
                .orElseThrow(() -> new IllegalArgumentException("Achievement not found"));

        return achievementRequirementService.getProgress(player, achievement.getRequirement());
    }
}


