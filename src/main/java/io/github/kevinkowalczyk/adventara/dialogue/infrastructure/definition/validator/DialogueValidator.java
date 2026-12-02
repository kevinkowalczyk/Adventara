package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import java.util.List;
import java.util.Set;

/** Validates raw dialogue definitions before their actions and conditions are mapped. */
public interface DialogueValidator {
    /**
     * Validates dialogues when no encounter definitions are available.
     *
     * @param dialogues the raw dialogue definitions
     * @param quests the IDs of known quests
     * @return all validation errors; empty for valid definitions
     */
    default List<DialogueValidationResult> validateAll(
            List<DialogueConfig> dialogues, Set<String> quests) {
        return validateAll(dialogues, quests, Set.of());
    }

    /**
     * Validates dialogue choices and references against the loaded catalogues.
     *
     * @param dialogues the raw dialogue definitions
     * @param quests the IDs of known quests
     * @param encounters the IDs of known encounters
     * @return all validation errors; empty for valid definitions
     */
    List<DialogueValidationResult> validateAll(
            List<DialogueConfig> dialogues, Set<String> quests, Set<String> encounters);
}
