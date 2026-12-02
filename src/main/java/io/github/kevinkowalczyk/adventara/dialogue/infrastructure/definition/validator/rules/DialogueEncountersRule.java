package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueChoiceConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.DialogueValidationResult;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** Validates encounter references and their association with START_ENCOUNTER choices. */
@Component
public class DialogueEncountersRule implements DialogueValidationRule {
    @Override
    public List<DialogueValidationResult> validate(DialogueValidationContext context) {
        List<DialogueValidationResult> errors = new ArrayList<>();
        if (context.dialogue().getNodes() == null) {
            return errors;
        }
        context.dialogue().getNodes().forEach((nodeKey, node) -> {
            if (node == null || node.getChoices() == null) {
                return;
            }
            for (int index = 0; index < node.getChoices().size(); index++) {
                DialogueChoiceConfig choice = node.getChoices().get(index);
                if (choice != null) {
                    validateChoice(context, choice, "node " + nodeKey + ", choice "
                            + (index + 1) + ": ", errors);
                }
            }
        });
        return errors;
    }

    private void validateChoice(DialogueValidationContext context, DialogueChoiceConfig choice,
                                String location, List<DialogueValidationResult> errors) {
        boolean startsEncounter = DialogueAction.START_ENCOUNTER.name().equals(choice.getAction());
        String encounter = choice.getEncounter();
        if (encounter == null) {
            if (startsEncounter) {
                addError(context, errors, location + "encounter is required for START_ENCOUNTER");
            }
            return;
        }
        if (encounter.isBlank()) {
            addError(context, errors, location + "encounter must not be blank");
        } else if (!context.encounters().contains(encounter)) {
            addError(context, errors, location + "encounter does not exist: " + encounter);
        }
        if (!startsEncounter) {
            addError(context, errors, location + "encounter is only allowed for START_ENCOUNTER");
        }
    }

    private void addError(DialogueValidationContext context, List<DialogueValidationResult> errors,
                          String message) {
        errors.add(new DialogueValidationResult(context.dialogue().getId(), message));
    }
}
