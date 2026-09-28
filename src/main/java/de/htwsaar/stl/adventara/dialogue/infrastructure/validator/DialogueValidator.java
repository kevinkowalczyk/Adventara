package de.htwsaar.stl.adventara.dialogue.infrastructure.validator;

import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueConfig;

import java.util.List;
import java.util.Set;

public interface DialogueValidator {

    List<DialogueValidationResult> validateAll(final List<DialogueConfig> dialogues, final Set<String> quests);

}
