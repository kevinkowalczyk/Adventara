package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.FileDefinitionConfig;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.QuestType;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;

/** SnakeYAML input model. Validation runs before this is mapped to a domain quest. */
@Getter @Setter
public class QuestConfig extends FileDefinitionConfig {
    private String id;
    private String name;
    private String description;
    private QuestType category;
    private boolean deprecated;
    private StartConfig start;
    private RequiresConfig requires;
    /** In the order of the file. */
    private Map<String, ObjectiveConfig> objectives;
    private RewardsConfig rewards;

    /** @return the categories the types of the objectives belong to, without objectives that have none */
    public Set<QuestType> objectiveCategories() {
        Set<QuestType> categories = EnumSet.noneOf(QuestType.class);
        if (objectives != null) {
            objectives.values().stream()
                    .filter(Objects::nonNull)
                    .map(ObjectiveConfig::getType)
                    .filter(Objects::nonNull)
                    .forEach(type -> categories.add(categoryOf(type)));
        }
        return categories;
    }

    private static QuestType categoryOf(ObjectiveType type) {
        return switch (type) {
            case ENTITY_KILL, COMPLETE_ENCOUNTER -> QuestType.FIGHTING;
            case DISCOVER_STRUCTURE, VISIT_LOCATION, TALK_TO_NPC -> QuestType.EXPLORATION;
            case BLOCK_BREAK, DELIVERY, CRAFT_ITEM -> QuestType.FARMING;
        };
    }
}
