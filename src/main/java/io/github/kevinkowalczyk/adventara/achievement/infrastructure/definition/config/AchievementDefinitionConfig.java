package io.github.kevinkowalczyk.adventara.achievement.infrastructure.definition.config;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Raw SnakeYAML input; semantic validation precedes domain mapping. */
@Getter
@Setter
public class AchievementDefinitionConfig {
    private String title;
    private String description;
    private String category;
    private String rank;
    private Integer sortOrder;
    private AchievementRequirementConfig requirement;
    private List<String> prerequisites;
}
