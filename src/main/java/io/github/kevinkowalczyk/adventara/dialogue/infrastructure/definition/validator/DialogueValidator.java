package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueValidationContext;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Runs all dialogue rules before the actions and conditions of any dialogue are mapped. */
@Component
@RequiredArgsConstructor
public class DialogueValidator {

    /** Every rule bean in the context, injected by Spring. */
    private final List<DialogueValidationRule> rules;

    /**
     * @param dialogues the complete raw catalogue
     * @param quests the IDs of known quests
     * @param encounters the IDs of known encounters
     * @return the problems of all dialogues
     */
    public ConfigProblems validateAll(List<DialogueConfig> dialogues, Set<String> quests, Set<String> encounters) {
        ConfigProblems problems = new ConfigProblems();
        for (DialogueConfig dialogue : dialogues) {
            ConfigProblems own = problems.in(dialogue.sourceFile(), dialogue.getId());
            var context = new DialogueValidationContext(dialogue, dialogues, quests, encounters);
            rules.forEach(rule -> rule.validate(context, own));
        }
        return problems;
    }
}
