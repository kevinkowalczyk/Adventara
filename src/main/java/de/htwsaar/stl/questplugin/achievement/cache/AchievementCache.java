package de.htwsaar.stl.questplugin.achievement.cache;

import de.htwsaar.stl.questplugin.achievement.model.AchievementType;
import de.htwsaar.stl.questplugin.achievement.model.PlayerAchievement;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface AchievementCache {

     //Spiechert Achievement eines Spielers
     void saveAchievement(PlayerAchievement playerAchievement);

     //Prüft ob ein bestimmtes Achievement schon existiert
     Optional<PlayerAchievement> getPlayerAchievement(UUID player, AchievementType achievementType);

     //alle Achievements eines Spielers holen
     Collection<PlayerAchievement> getAllPlayerAchievements(UUID player);
}
