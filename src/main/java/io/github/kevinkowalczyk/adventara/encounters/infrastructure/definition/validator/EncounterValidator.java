package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import java.util.List;

public interface EncounterValidator {
    /**
     * Collects semantic errors before any configurations are mapped into domain definitions.
     * Checks catalogue-wide ID uniqueness without consulting live worlds or spawning entities.
     *
     * @param encounters raw catalogue, including null entries representing empty YAML documents
     * @return immutable validation errors; empty when all definitions are valid
     */
    List<EncounterValidationResult> validateAll(List<EncounterConfig> encounters);
}
