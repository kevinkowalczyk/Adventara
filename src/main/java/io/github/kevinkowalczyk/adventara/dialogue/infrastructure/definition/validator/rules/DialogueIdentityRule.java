package io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.config.DialogueConfig;
import io.github.kevinkowalczyk.adventara.dialogue.infrastructure.definition.validator.DialogueValidationResult;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Component
public class DialogueIdentityRule implements DialogueValidationRule {

    @Override
    public List<DialogueValidationResult> validate(DialogueValidationContext context) {
        DialogueConfig dialogue = context.dialogue();
        String id = dialogue.getId();
        List<DialogueValidationResult> errors = new ArrayList<>();

        if (StringUtils.isBlank(id)) {
            errors.add(new DialogueValidationResult(id, "id must not be blank"));
        } else if (context.allDialogues().stream()
                .filter(Objects::nonNull)
                .filter(other -> id.equals(other.getId()))
                .count() > 1) {
            errors.add(new DialogueValidationResult(id, "duplicate dialogue id: " + id));
        }

        if (StringUtils.isBlank(dialogue.getStart())) {
            errors.add(new DialogueValidationResult(id, "start must not be blank"));
        }

        if (dialogue.getNodes() == null || dialogue.getNodes().isEmpty()) {
            errors.add(new DialogueValidationResult(id, "nodes must not be empty"));
        } else if (StringUtils.isNotBlank(dialogue.getStart())
                && !dialogue.getNodes().containsKey(dialogue.getStart())) {
            errors.add(new DialogueValidationResult(id,
                    "start node does not exist: " + dialogue.getStart()));
        }

        return errors;
    }
}
