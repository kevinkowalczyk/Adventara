package de.htwsaar.stl.questplugin.dialogue.domain.validator.rules;

import de.htwsaar.stl.questplugin.dialogue.domain.validator.DialogueValidationResult;

import java.util.List;

public interface DialogueValidationRule {

    List<DialogueValidationResult> validate(DialogueValidationContext context);

}
