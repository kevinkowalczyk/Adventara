package de.htwsaar.stl.questplugin.dialogue.domain.validator.rules;

import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueConfig;
import java.util.List;
import java.util.Set;

public record DialogueValidationContext(
        DialogueConfig dialogue,
        List<DialogueConfig> allDialogues,
        Set<String> quests
) {}
