package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.parser;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.exception.EncounterParseException;
import java.io.InputStream;

public interface EncounterParser {
    /**
     * Reads one raw encounter definition without semantic validation or domain mapping.
     *
     * @param inputStream YAML input owned and closed by the caller
     * @return parsed config, or null for an empty document to be reported by validation
     * @throws EncounterParseException if YAML syntax, keys, shapes or scalar types are invalid
     */
    EncounterConfig parse(InputStream inputStream);
}
