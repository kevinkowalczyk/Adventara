package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionValidator;

/** Checks one aspect of an encounter. {@code EncounterValidator} picks up every rule that is a Spring bean. */
public interface EncounterValidationRule extends DefinitionValidator<EncounterValidationContext> {
}
