package de.htwsaar.stl.adventara.achievement.bukkit;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementType;

import java.util.UUID;

public record AchievementView(UUID player,
                              AchievementType achievementType,
                              Achievement achievement,
                              int progress,
                              boolean completed) {
}