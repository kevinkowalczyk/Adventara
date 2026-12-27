package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueChoiceConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/** One raw dialogue with everything it may refer to. */
public record DialogueValidationContext(
        DialogueConfig dialogue,
        List<DialogueConfig> allDialogues,
        Set<String> quests,
        Set<String> encounters
) {

    /** @param choiceCheck gets the path of every choice, e.g. {@code nodes.greeting.choices[1]}, and the choice */
    void eachChoice(ConfigProblems problems, BiConsumer<String, DialogueChoiceConfig> choiceCheck) {
        if (dialogue.getNodes() == null) {
            return;
        }
        dialogue.getNodes().forEach((key, node) -> {
            if (node != null) {
                problems.each("nodes." + key + ".choices", node.getChoices(), choiceCheck);
            }
        });
    }
}
