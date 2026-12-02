package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config;

import lombok.Getter;
import lombok.Setter;

/** Raw optional kill area; incomplete data is reported by the quest validator. */
@Getter
@Setter
public class AreaConfig {
    private String displayName;
    private String world;
    private AreaCenterConfig center;
    private Double radius;
}
