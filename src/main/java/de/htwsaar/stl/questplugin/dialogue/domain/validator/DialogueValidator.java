package de.htwsaar.stl.questplugin.dialogue.domain.validator;

import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueConfig;

import java.util.List;
import java.util.Set;

public interface DialogueValidator {

    List<DialogueValidationResult> validateAll(final List<DialogueConfig> dialogues, final Set<String> quests);

}
