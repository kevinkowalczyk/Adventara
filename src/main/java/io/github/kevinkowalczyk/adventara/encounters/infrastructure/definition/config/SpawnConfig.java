package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config;

import lombok.Getter;
import lombok.Setter;

/** Raw YAML values; the radius defaults to the one of the referenced area. */
@Getter
@Setter
public class SpawnConfig {
    private String area;
    private Double radius;
}
