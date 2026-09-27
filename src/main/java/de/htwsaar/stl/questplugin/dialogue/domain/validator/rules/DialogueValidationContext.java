package de.htwsaar.stl.questplugin.dialogue.domain.validator.rules;

import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueConfig;
import java.util.List;

public record DialogueValidationContext(
        DialogueConfig dialogue,
        List<DialogueConfig> allDialogues
) {}
