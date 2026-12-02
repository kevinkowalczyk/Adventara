package io.github.kevinkowalczyk.adventara.achievement.domain.service;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import java.util.List;
import java.util.Optional;

/** Read-only access to the immutable achievement catalogue needed by pure domain rules. */
public interface AchievementDefinitionLookup {
    /**
     * @param achievementId stable achievement ID
     * @return the configured definition, or empty for unknown or historical IDs
     */
    Optional<Achievement> getAchievement(String achievementId);

    /**
     * @param achievementId prerequisite achievement ID
     * @return IDs of achievements that list it as a prerequisite, in catalogue order
     */
    List<String> dependentsOf(String achievementId);
}
