package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.NamespacedKeys;
import lombok.Getter;
import lombok.Setter;

/** Raw YAML values; missing fields and unknown targets are retained for validation. */
@Getter
@Setter
public class EnemyConfig {
    private String target;
    private Integer amount;

    /** @return the target with its namespace, which may be omitted in the file */
    public String getTarget() {
        return NamespacedKeys.qualified(target);
    }
}
