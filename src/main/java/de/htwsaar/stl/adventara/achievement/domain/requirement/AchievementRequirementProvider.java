package de.htwsaar.stl.adventara.achievement.domain.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;

import java.util.UUID;

public interface AchievementRequirementProvider {

    int getProgress(UUID player, AchievementRequirement requirement);

    // sagt welchen Achievement requirement type es überprüfen kann
    AchievementRequirementType getSupportedType();
}