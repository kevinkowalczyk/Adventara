package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidationResult;
import java.util.List;

public interface EncounterValidationRule {
    /**
     * Checks one aspect of a raw encounter definition without modifying its configuration.
     *
     * @param context current definition and complete catalogue for reference checks
     * @return errors with field paths, or an empty list when this rule accepts the definition
     */
    List<EncounterValidationResult> validate(EncounterValidationContext context);
}
