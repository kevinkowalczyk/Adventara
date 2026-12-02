package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config;

import lombok.Getter;
import lombok.Setter;

/** Raw SnakeYAML input; semantic validation precedes domain mapping. */
@Getter
@Setter
public class AchievementRequirementConfig {
    private String type;
    private String target;
    private Integer amount;
}
