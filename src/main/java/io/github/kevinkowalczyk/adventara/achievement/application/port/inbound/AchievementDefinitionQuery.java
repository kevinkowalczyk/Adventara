package io.github.kevinkowalczyk.adventara.achievement.application.port.inbound;

import io.github.kevinkowalczyk.adventara.achievement.domain.model.definition.Achievement;
import java.util.Optional;

/** Read access to configured achievement definitions for other features. */
public interface AchievementDefinitionQuery {
    /**
     * @param achievementId stable achievement ID
     * @return the configured definition, or empty for unknown or historical IDs
     */
    Optional<Achievement> definition(String achievementId);
}
