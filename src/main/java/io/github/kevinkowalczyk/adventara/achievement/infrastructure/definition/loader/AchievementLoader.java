package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import java.util.Map;
import java.util.Optional;

public interface AchievementLoader {
    /**
     * Reads, validates, and maps the complete achievements.yml catalogue.
     *
     * @return immutable domain definitions keyed by stable achievement IDs; empty if the file is missing or empty
     * @throws RuntimeException if reading, parsing, or semantic/reference validation fails
     */
    Map<String, Achievement> loadAllAchievements();

    /**
     * Loads a definition after validating the complete catalogue, including cross-ID references.
     *
     * @param achievementId stable configured ID to look up
     * @return mapped definition, or empty if the validated catalogue does not contain the ID
     * @throws RuntimeException if reading, parsing, or semantic/reference validation fails
     */
    Optional<Achievement> loadAchievement(String achievementId);
}
