package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config;

import lombok.Getter;
import lombok.Setter;

/** Raw YAML values; missing fields and unknown targets are retained for validation. */
@Getter
@Setter
public class SpawnConfig {
    private String world;
    private CenterConfig center;
    private Double radius;
}
