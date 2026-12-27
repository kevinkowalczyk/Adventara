package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import java.util.List;
import java.util.Set;

/** One raw encounter, the complete catalogue for checks across encounters and the ids of all areas. */
public record EncounterValidationContext(
        EncounterConfig encounter, List<EncounterConfig> allEncounters, Set<String> areaIds) {
}
