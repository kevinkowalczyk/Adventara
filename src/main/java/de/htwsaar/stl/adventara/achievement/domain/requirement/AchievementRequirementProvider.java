package de.htwsaar.stl.adventara.achievement.domain.requirement;

import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirement;
import de.htwsaar.stl.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Reads canonical progress from an existing source cache or achievement action statistics. */
public interface AchievementRequirementProvider {
    /**
     * Supplies stable distinct identities for overlap-safe load-time reconciliation.
     *
     * @param playerId player whose completed/discovered identities are read
     * @param requirement typed requirement belonging to this provider's supported source
     * @return identities for distinct-count sources; empty for levels or cumulative action counters
     * @throws RuntimeException if the source cache cannot be read
     */
    default Optional<Set<String>> getDistinctIdentities(
            UUID playerId,
            AchievementRequirement requirement
    ) {
        return Optional.empty();
    }

    /**
     * Reads current progress without changing player state or consulting configuration strings.
     *
     * @param playerId player whose progress is measured
     * @param requirement validated typed requirement belonging to this provider
     * @return source progress in units of completed identities, level, or cumulative eligible
     * actions
     * @throws RuntimeException if the source cache cannot be read
     */
    int getProgress(UUID playerId, AchievementRequirement requirement);

    /**
     * Identifies the source supported by this provider for startup registration.
     *
     * @return the unique requirement type handled by this provider
     */
    AchievementRequirementType getSupportedType();
}
