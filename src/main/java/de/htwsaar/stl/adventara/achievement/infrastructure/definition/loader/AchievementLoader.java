package de.htwsaar.stl.adventara.achievement.infrastructure.definition.loader;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;

import java.util.Map;
import java.util.Optional;

public interface AchievementLoader {

    Map<String, Achievement> loadAllAchievements();

    Optional<Achievement> loadAchievement(String achievementId);

}