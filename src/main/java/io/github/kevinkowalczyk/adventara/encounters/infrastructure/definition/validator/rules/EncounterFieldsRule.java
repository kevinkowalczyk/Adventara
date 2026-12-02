package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.EncounterValidationResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class EncounterFieldsRule implements EncounterValidationRule {
    @Override
    public List<EncounterValidationResult> validate(EncounterValidationContext context) {
        var config = context.encounter();
        List<EncounterValidationResult> errors = new ArrayList<>();
        String id = config.getId();
        if (id == null || id.isBlank()) {
            errors.add(context.error("id", "must not be blank"));
        } else if (context.allEncounters().stream().filter(Objects::nonNull)
                .filter(other -> id.equals(other.getId())).count() > 1) {
            errors.add(context.error("id", "duplicate encounter id: " + id));
        }
        if (config.getTimeoutSeconds() == null || config.getTimeoutSeconds() <= 0) {
            errors.add(context.error("timeout-seconds", "must be a positive integer"));
        }
        return errors;
    }
}
