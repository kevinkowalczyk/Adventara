package de.htwsaar.stl.adventara.achievement.infrastructure.cache;

import de.htwsaar.stl.adventara.achievement.domain.model.PlayerAchievement;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AchievementCacheImpl implements AchievementCache {

    private final Map<UUID, Map<String, PlayerAchievement>> achievementsCache = new ConcurrentHashMap<>();

    @Override
    public void saveAchievement(PlayerAchievement playerAchievement) {

        achievementsCache.compute(playerAchievement.getPlayer(), (ignored, playerAchievements) -> {
            if (playerAchievements == null) {
                playerAchievements = new ConcurrentHashMap<>();
            }
            playerAchievements.put(playerAchievement.getAchievementId(), playerAchievement);
            return playerAchievements;
        });
    }

    @Override
    //sucht ein bestimmtes Achievement und gibt Optional.empty() zurück wenn nichts existiert
    public Optional<PlayerAchievement> getPlayerAchievement(UUID player, String achievementId) {

        Map<String, PlayerAchievement> playerAchievements = achievementsCache.get(player);

        if (playerAchievements == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(playerAchievements.get(achievementId));
    }

    @Override
    //gibt alle Achievements des Spielers zurück oder eine leere Collection
    // wenn der Spieler noch keine archievements hat
    public Collection<PlayerAchievement> getAllPlayerAchievements(UUID player) {
        Map<String, PlayerAchievement> playerAchievements = achievementsCache.get(player);

        if (playerAchievements == null) {
            return Collections.emptyList();
        }
        return List.copyOf(playerAchievements.values());
    }

}
