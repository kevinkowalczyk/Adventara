package de.htwsaar.stl.questplugin.achievement.requirement;

import de.htwsaar.stl.questplugin.achievement.model.AchievementRequirement;
import de.htwsaar.stl.questplugin.achievement.model.AchievementRequirementType;

import java.util.UUID;

public interface AchievementRequirementProvider {

    int getProgress(UUID player, AchievementRequirement requirement);

    // sagt welchen Achievement requirement type es überprüfen kann
    AchievementRequirementType getSupportedType();
}