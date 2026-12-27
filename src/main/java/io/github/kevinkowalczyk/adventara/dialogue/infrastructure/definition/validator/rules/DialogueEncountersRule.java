package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.dialogue.domain.model.DialogueAction;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueChoiceConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

/** Validates encounter references and their association with START_ENCOUNTER choices. */
@Component
public class DialogueEncountersRule implements DialogueValidationRule {

    @Override
    public void validate(DialogueValidationContext context, ConfigProblems problems) {
        context.eachChoice(problems, (path, choice) ->
                validateChoice(path + ".encounter", choice, context, problems));
    }

    private static void validateChoice(
            String path, DialogueChoiceConfig choice, DialogueValidationContext context, ConfigProblems problems) {
        boolean startsEncounter = DialogueAction.START_ENCOUNTER.name().equals(choice.getAction());
        String encounter = choice.getEncounter();
        if (encounter == null) {
            problems.check(!startsEncounter, path, "is required for START_ENCOUNTER");
            return;
        }
        if (problems.notBlank(path, encounter)) {
            problems.check(context.encounters().contains(encounter), path, "does not exist: " + encounter);
        }
        problems.check(startsEncounter, path, "is only allowed for START_ENCOUNTER");
    }
}
