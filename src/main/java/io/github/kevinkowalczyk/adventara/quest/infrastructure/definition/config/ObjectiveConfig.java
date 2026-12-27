package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.NamespacedKeys;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import lombok.Getter;
import lombok.Setter;

/**
 * Raw objective fields read from YAML; invalid combinations are validated before mapping. Its key is the key of
 * the {@code objectives} map. The getters of {@code target}, {@code tag} and {@code item} add an omitted namespace.
 */
@Getter @Setter
public class ObjectiveConfig {
    private String title;
    private ObjectiveType type;
    private String target;
    private String tag;
    private String npc;
    private String item;
    private String encounter;
    private String area;
    private Integer amount = 1;

    public String getTarget() {
        // Structures are constants without a namespace.
        return type == ObjectiveType.DISCOVER_STRUCTURE ? target : NamespacedKeys.qualified(target);
    }

    public String getTag() {
        return NamespacedKeys.qualified(tag);
    }

    public String getItem() {
        return NamespacedKeys.qualified(item);
    }

    /** An empty value keeps the default of one. */
    public void setAmount(Integer amount) {
        this.amount = amount == null ? 1 : amount;
    }
}
