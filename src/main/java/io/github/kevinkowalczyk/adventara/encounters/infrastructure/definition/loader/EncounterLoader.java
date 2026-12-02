package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.loader;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import java.io.IOException;
import java.util.List;

public interface EncounterLoader {
    /**
     * Loads raw definitions from the encounters subdirectory in the supplied order.
     * Non-YAML names and malformed YAML files are skipped, matching quest and dialogue loaders.
     * Validation and mapping remain separate steps; empty documents are retained as null configs.
     *
     * @param resourceNames file names relative to the encounters directory
     * @return raw configurations for subsequent catalogue validation and domain mapping
     * @throws IOException if a requested YAML file cannot be opened or read
     */
    List<EncounterConfig> loadAll(List<String> resourceNames) throws IOException;
}
