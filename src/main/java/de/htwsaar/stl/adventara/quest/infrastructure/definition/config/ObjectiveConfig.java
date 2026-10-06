package de.htwsaar.stl.adventara.quest.infrastructure.definition.config;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ObjectiveType;
import lombok.Getter;
import lombok.Setter;

/** Raw objective fields read from YAML; invalid combinations are validated before mapping. */
@Getter @Setter
public class ObjectiveConfig {
    private String key;
    private String title;
    private ObjectiveType type;
    private QuestTargetType target;
    private String npc;
    private String item;
    private int amount = 1;
    private AreaConfig area;
}
