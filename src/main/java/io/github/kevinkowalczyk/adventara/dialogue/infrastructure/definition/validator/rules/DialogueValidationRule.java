package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.DialogueValidationResult;

import java.util.List;

public interface DialogueValidationRule {

    List<DialogueValidationResult> validate(DialogueValidationContext context);

}
