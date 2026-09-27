package de.htwsaar.stl.questplugin.dialogue.domain.validator;

import de.htwsaar.stl.questplugin.dialogue.domain.config.DialogueConfig;
import de.htwsaar.stl.questplugin.dialogue.domain.validator.rules.DialogueValidationContext;
import de.htwsaar.stl.questplugin.dialogue.domain.validator.rules.DialogueValidationRule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DialogueValidatorImpl implements DialogueValidator {

    private final List<DialogueValidationRule> rules;

    @Override
    public List<DialogueValidationResult> validateAll(List<DialogueConfig> dialogues) {
        List<DialogueValidationResult> errors = new ArrayList<>();

        for (DialogueConfig dialogue : dialogues) {
            if (dialogue == null) {
                errors.add(new DialogueValidationResult("<unknown>", "dialogue definition must not be null"));
                continue;
            }

            DialogueValidationContext context = new DialogueValidationContext(dialogue, dialogues);
            for (DialogueValidationRule rule : rules) {
                errors.addAll(rule.validate(context));
            }
        }

        return List.copyOf(errors);
    }
}
