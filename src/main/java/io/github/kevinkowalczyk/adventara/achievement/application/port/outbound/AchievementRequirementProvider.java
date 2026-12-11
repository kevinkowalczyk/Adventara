package io.github.kevinkowalczyk.adventara.achievement.application.port.outbound;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementProgressKey;
import io.github.kevinkowalczyk.adventara.achievement.domain.model.requirement.AchievementRequirementType;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Reads canonical progress from an existing source cache or achievement action statistics. */
public interface AchievementRequirementProvider {
    /**
     * Supplies stable distinct identities for overlap-safe load-time reconciliation.
     *
     * @param playerId player whose completed/discovered identities are read
     * @param key typed measurement belonging to this provider's supported source
     * @return identities for distinct-count sources; empty for levels or cumulative action counters
     * @throws RuntimeException if the source cache cannot be read
     */
    default Optional<Set<String>> getDistinctIdentities(
            UUID playerId,
            AchievementProgressKey key
    ) {
        return Optional.empty();
    }

    /**
     * Reads current progress without changing player state or consulting configuration strings.
     *
     * @param playerId player whose progress is measured
     * @param key validated source and target belonging to this provider
     * @return source progress in units of completed identities, level, or cumulative eligible
     * actions
     * @throws RuntimeException if the source cache cannot be read
     */
    int getProgress(UUID playerId, AchievementProgressKey key);

    /**
     * Identifies the source supported by this provider for startup registration.
     *
     * @return the unique requirement type handled by this provider
     */
    AchievementRequirementType getSupportedType();
}
