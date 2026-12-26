package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueValidationContext;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules.DialogueValidationRule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class DialogueValidatorImpl implements DialogueValidator {

    private final List<DialogueValidationRule> rules;

    @Override
    public List<DialogueValidationResult> validateAll(
            List<DialogueConfig> dialogues, Set<String> quests, Set<String> encounters) {
        List<DialogueValidationResult> errors = new ArrayList<>();

        for (DialogueConfig dialogue : dialogues) {
            if (dialogue == null) {
                errors.add(new DialogueValidationResult("<unknown>", "dialogue definition must not be null"));
                continue;
            }

            DialogueValidationContext context = new DialogueValidationContext(
                    dialogue, dialogues, Set.copyOf(quests), Set.copyOf(encounters));
            for (DialogueValidationRule rule : rules) {
                rule.validate(context).forEach(error -> errors.add(error.inFile(dialogue.sourceFile())));
            }
        }

        return List.copyOf(errors);
    }
}
