package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.DefinitionValidator;

/** Checks one aspect of a dialogue. {@code DialogueValidator} picks up every rule that is a Spring bean. */
public interface DialogueValidationRule extends DefinitionValidator<DialogueValidationContext> {
}
