package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.FileDefinitionConfig;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Raw YAML values; missing fields and unknown targets are retained for validation. */
@Getter
@Setter
public class EncounterConfig extends FileDefinitionConfig {
    private String id;
    private SpawnConfig spawn;
    private List<WaveConfig> waves;
    private Integer timeoutSeconds;
}
