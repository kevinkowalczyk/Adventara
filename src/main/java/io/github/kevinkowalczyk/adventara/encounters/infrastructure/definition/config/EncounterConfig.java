package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Raw YAML values; missing fields and unknown targets are retained for validation. */
@Getter
@Setter
public class EncounterConfig {
    private String id;
    private SpawnConfig spawn;
    private List<WaveConfig> waves;
    private Integer timeoutSeconds;
}
