package io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.area;

import lombok.Getter;
import lombok.Setter;

/** Raw entry of {@code areas.yml}; incomplete data is reported by the validator. */
@Getter @Setter
public class AreaConfig {
    private String name;
    private String world;
    private AreaCenterConfig center;
    private Double radius;
}
