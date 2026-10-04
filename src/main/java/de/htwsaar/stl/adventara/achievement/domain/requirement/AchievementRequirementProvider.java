package de.htwsaar.stl.adventara.achievement.domain.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;

import java.util.UUID;

public interface AchievementRequirementProvider {

    /** Distinct canonical identities permit overlap-safe reconciliation of events during a load. */
    default java.util.Optional<java.util.Set<String>> getDistinctIdentities(UUID player, AchievementRequirement requirement) {
        return java.util.Optional.empty();
    }

    int getProgress(UUID player, AchievementRequirement requirement);

    // sagt welchen Achievement requirement type es überprüfen kann
    AchievementRequirementType getSupportedType();
}