package de.htwsaar.stl.questplugin.quest.definition.config;

import de.htwsaar.stl.questplugin.quest.enums.QuestType;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/** SnakeYAML input model. Validation runs before this is mapped to a domain quest. */
@Getter @Setter
public class QuestConfig {
    private String id;
    private String name;
    private String description;
    private QuestType questType;
    private boolean deprecated;
    private List<ObjectiveConfig> objectives = List.of();
    private List<RewardConfig> rewards = List.of();
    private List<RequirementConfig> requirements = List.of();
}
