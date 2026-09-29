package de.htwsaar.stl.adventara.dialogue.infrastructure.validator.rules;

import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueConfig;
import java.util.List;
import java.util.Set;

public record DialogueValidationContext(
        DialogueConfig dialogue,
        List<DialogueConfig> allDialogues,
        Set<String> quests
) {}
