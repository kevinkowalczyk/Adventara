package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

@Component
public class DialogueIdentityRule implements DialogueValidationRule {

    @Override
    public void validate(DialogueValidationContext context, ConfigProblems problems) {
        DialogueConfig dialogue = context.dialogue();
        String id = dialogue.getId();
        if (problems.notBlank("id", id)) {
            problems.check(context.allDialogues().stream().filter(other -> id.equals(other.getId())).count() == 1,
                    "id", "is used by more than one dialogue");
        }
        boolean hasStart = problems.notBlank("start", dialogue.getStart());
        if (dialogue.getNodes() == null || dialogue.getNodes().isEmpty()) {
            problems.add("nodes", "must not be empty");
        } else if (hasStart) {
            problems.check(dialogue.getNodes().containsKey(dialogue.getStart()), "start",
                    "is no node of this dialogue: " + dialogue.getStart());
        }
    }
}
