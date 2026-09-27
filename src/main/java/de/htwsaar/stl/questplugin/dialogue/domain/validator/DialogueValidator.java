package de.htwsaar.stl.questplugin.dialogue.domain.validator;

import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueConfig;

import java.util.List;

public interface DialogueValidator {

    List<DialogueValidationResult> validateAll(final List<DialogueConfig> dialogues);

}
