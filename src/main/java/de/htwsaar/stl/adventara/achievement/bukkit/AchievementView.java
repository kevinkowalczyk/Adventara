package de.htwsaar.stl.adventara.achievement.bukkit;

import de.htwsaar.stl.adventara.achievement.domain.model.Achievement;

import java.util.UUID;

public record AchievementView(UUID player,
                              String achievementId,
                              Achievement achievement,
                              int progress,
                              boolean completed) {
}