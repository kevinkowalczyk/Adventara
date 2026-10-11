package de.htwsaar.stl.adventara.dialogue.infrastructure.definition.validator.rules;

import de.htwsaar.stl.adventara.dialogue.infrastructure.definition.validator.DialogueValidationResult;

import java.util.List;

public interface DialogueValidationRule {

    List<DialogueValidationResult> validate(DialogueValidationContext context);

}
