package de.htwsaar.stl.questplugin.minecraft.achievements;

import de.htwsaar.stl.questplugin.achievement.model.Achievement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementType;

import java.util.UUID;

public record AchievementView(UUID player,
                              AchievementType achievementType,
                              Achievement achievement,
                              int progress,
                              boolean completed) {
}