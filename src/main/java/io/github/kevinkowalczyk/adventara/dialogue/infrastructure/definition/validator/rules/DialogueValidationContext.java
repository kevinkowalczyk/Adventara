package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import java.util.List;
import java.util.Set;

public record DialogueValidationContext(
        DialogueConfig dialogue,
        List<DialogueConfig> allDialogues,
        Set<String> quests,
        Set<String> encounters
) {
    public DialogueValidationContext(DialogueConfig dialogue, List<DialogueConfig> allDialogues,
                                     Set<String> quests) {
        this(dialogue, allDialogues, quests, Set.of());
    }
}
