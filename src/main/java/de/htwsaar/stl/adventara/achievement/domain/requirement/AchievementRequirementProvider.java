package de.htwsaar.stl.adventara.achievement.domain.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.AchievementRequirementType;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface AchievementRequirementProvider {
    /** Distinct canonical identities permit overlap-safe reconciliation of events during a load. */
    default Optional<Set<String>> getDistinctIdentities(
            UUID playerId, AchievementRequirement requirement) {
        return Optional.empty();
    }

    /**
     * Providers may additionally validate configured references against their own definition
     * source.
     */
    default void validateRequirement(AchievementRequirement requirement) {
        getSupportedType().validateTarget(requirement.getTarget(), requirement.getAmount());
    }

    int getProgress(UUID playerId, AchievementRequirement requirement);

    AchievementRequirementType getSupportedType();
}
