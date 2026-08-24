package de.htwsaar.stl.questplugin.achievement.service;

import de.htwsaar.stl.questplugin.achievement.cache.AchievementCache;
import de.htwsaar.stl.questplugin.achievement.model.AchievementType;
import de.htwsaar.stl.questplugin.achievement.model.PlayerAchievement;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AchievementServiceImpl implements AchievementService {

    private final AchievementCache  achievementCache;

    @Override
    public Optional<PlayerAchievement> getAchievement(UUID player, AchievementType achievementType) {

        return achievementCache.getAchievement(player, achievementType);
    }

    @Override
    public Collection<PlayerAchievement> getAllAchievements(UUID player) {

        return achievementCache.getAllAchievements(player);
    }

    @Override
    public PlayerAchievement unlockAchievement(UUID player, AchievementType achievementType) {

        Optional<PlayerAchievement> existingArchievement = achievementCache.getAchievement(player, achievementType);

        if(existingArchievement.isPresent()) {
            return existingArchievement.get();
        }

        PlayerAchievement newPlayerAchievement = new PlayerAchievement(player, achievementType, LocalDateTime.now());

        achievementCache.saveAchievement(newPlayerAchievement);

        return newPlayerAchievement;

    }

}
