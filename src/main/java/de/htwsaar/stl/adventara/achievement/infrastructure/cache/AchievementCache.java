package de.htwsaar.stl.adventara.achievement.infrastructure.cache;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementSnapshot;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementPlayerState;
import de.htwsaar.stl.adventara.achievement.domain.model.PlayerAchievement;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

public interface AchievementCache {
     <T> T withPlayer(UUID player, Function<AchievementPlayerState, T> action);
     AchievementSnapshot snapshot(UUID player);
     void replace(UUID player, AchievementSnapshot snapshot);
     void remove(UUID player);


     //Spiechert Achievement eines Spielers
     void saveAchievement(PlayerAchievement playerAchievement);

     //Prüft ob ein bestimmtes Achievement schon existiert
     Optional<PlayerAchievement> getPlayerAchievement(UUID player, String achievementId);

     //alle Achievements eines Spielers holen
     Collection<PlayerAchievement> getAllPlayerAchievements(UUID player);
}
