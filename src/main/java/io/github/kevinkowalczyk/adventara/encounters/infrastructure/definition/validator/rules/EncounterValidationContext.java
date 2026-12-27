package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import java.util.List;

/** One raw encounter and the complete catalogue for checks across encounters. */
public record EncounterValidationContext(EncounterConfig encounter, List<EncounterConfig> allEncounters) {
}
