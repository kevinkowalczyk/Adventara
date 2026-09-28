package de.htwsaar.stl.adventara.achievement.infrastructure.definition.loader;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementType;

import java.util.Map;
import java.util.Optional;

public interface AchievementLoader {

    Map<AchievementType, Achievement> loadAllAchievements();

    Optional<Achievement> loadAchievement(AchievementType achievementType);

}