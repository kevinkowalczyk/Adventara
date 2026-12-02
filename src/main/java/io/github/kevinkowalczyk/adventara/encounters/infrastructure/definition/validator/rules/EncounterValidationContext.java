package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidationResult;
import java.util.List;

public record EncounterValidationContext(EncounterConfig encounter,
        List<EncounterConfig> allEncounters) {
    public EncounterValidationResult error(String field, String message) {
        return new EncounterValidationResult(encounter.getId(), field, message);
    }
}
