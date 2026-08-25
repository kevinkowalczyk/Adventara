package de.htwsaar.stl.questplugin.achievement.loader;

import de.htwsaar.stl.questplugin.achievement.model.Achievement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementType;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

public interface AchievementLoader {

    Map<AchievementType, Achievement> loadAllAchievements();

    Optional<Achievement> loadAchievement(AchievementType achievementType);

}