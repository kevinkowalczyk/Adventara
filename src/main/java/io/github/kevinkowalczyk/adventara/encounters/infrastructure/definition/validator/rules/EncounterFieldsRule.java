package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

@Component
public class EncounterFieldsRule implements EncounterValidationRule {

    @Override
    public void validate(EncounterValidationContext context, ConfigProblems problems) {
        var config = context.encounter();
        String id = config.getId();
        if (problems.notBlank("id", id)) {
            problems.check(context.allEncounters().stream().filter(other -> id.equals(other.getId())).count() == 1,
                    "id", "is used by more than one encounter");
        }
        problems.required("timeout-seconds", config.getTimeoutSeconds(), "must be positive", seconds -> seconds > 0);
    }
}
