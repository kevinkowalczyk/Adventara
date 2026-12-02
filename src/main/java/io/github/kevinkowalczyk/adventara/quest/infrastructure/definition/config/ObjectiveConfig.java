package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import lombok.Getter;
import lombok.Setter;

/** Raw objective fields read from YAML; invalid combinations are validated before mapping. */
@Getter @Setter
public class ObjectiveConfig {
    private String key;
    private String title;
    private ObjectiveType type;
    private String target;
    private String tag;
    private String npc;
    private String item;
    private int amount = 1;
    private AreaConfig area;
    public void setTarget(String target) {
        this.target = target;
    }

}
