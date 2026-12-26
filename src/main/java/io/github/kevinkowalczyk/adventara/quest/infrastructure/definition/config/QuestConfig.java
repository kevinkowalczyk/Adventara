package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.FileDefinitionConfig;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Availability;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/** SnakeYAML input model. Validation runs before this is mapped to a domain quest. */
@Getter @Setter
public class QuestConfig extends FileDefinitionConfig {
    private String id;
    private String name;
    private String description;
    private Availability method = Availability.DEFAULT;
    private QuestType questType;
    private boolean deprecated;
    private List<ObjectiveConfig> objectives = List.of();
    private List<RewardConfig> rewards = List.of();
    private List<RequirementConfig> requirements = List.of();
}
