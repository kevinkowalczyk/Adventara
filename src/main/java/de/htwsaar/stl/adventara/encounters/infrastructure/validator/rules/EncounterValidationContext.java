package de.htwsaar.stl.adventara.encounters.infrastructure.validator.rules;

import de.htwsaar.stl.adventara.encounters.infrastructure.config.EncounterConfig;
import de.htwsaar.stl.adventara.encounters.infrastructure.validator.EncounterValidationResult;
import java.util.List;

public record EncounterValidationContext(EncounterConfig encounter,
        List<EncounterConfig> allEncounters) {
    public EncounterValidationResult error(String field, String message) {
        return new EncounterValidationResult(encounter.getId(), field, message);
    }
}
