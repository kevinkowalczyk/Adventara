package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config;

import lombok.Getter;
import lombok.Setter;

/** Raw horizontal center coordinates; null distinguishes missing coordinates from zero. */
@Getter
@Setter
public class AreaCenterConfig {
    private Double x;
    private Double z;
}
