package de.htwsaar.stl.adventara.encounters.infrastructure.definition.validator;

import de.htwsaar.stl.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.validator.rules.EncounterValidationContext;
import de.htwsaar.stl.adventara.encounters.infrastructure.definition.validator.rules.EncounterValidationRule;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class EncounterValidatorImpl implements EncounterValidator {
    private final List<EncounterValidationRule> rules;

    public EncounterValidatorImpl(List<EncounterValidationRule> rules) {
        this.rules = List.copyOf(rules);
    }

    @Override
    public List<EncounterValidationResult> validateAll(List<EncounterConfig> encounters) {
        Objects.requireNonNull(encounters, "encounters");
        List<EncounterValidationResult> errors = new ArrayList<>();
        for (EncounterConfig encounter : encounters) {
            if (encounter == null) {
                errors.add(new EncounterValidationResult(null, "definition",
                        "definition must not be null"));
                continue;
            }
            var context = new EncounterValidationContext(encounter, encounters);
            for (EncounterValidationRule rule : rules) {
                errors.addAll(rule.validate(context));
            }
        }
        return List.copyOf(errors);
    }
}
