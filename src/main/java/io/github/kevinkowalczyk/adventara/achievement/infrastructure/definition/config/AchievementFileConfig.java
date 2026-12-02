package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config;

import java.util.Map;
import lombok.Getter;
import lombok.Setter;

/** Raw SnakeYAML input; semantic validation precedes domain mapping. */
@Getter
@Setter
public class AchievementFileConfig {
    private Map<String, AchievementDefinitionConfig> achievements;
}
