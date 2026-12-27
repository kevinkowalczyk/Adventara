package io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator;

import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.config.EncounterConfig;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterValidationContext;
import io.github.kevinkowalczyk.adventara.encounters.infrastructure.definition.validator.rules.EncounterValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Runs all encounter rules before any definition is mapped. They consult no live worlds and spawn nothing. */
@Component
@RequiredArgsConstructor
public class EncounterValidator {

    /** Every rule bean in the context, injected by Spring. */
    private final List<EncounterValidationRule> rules;

    /**
     * @param encounters the complete raw catalogue
     * @param areaIds ids of the areas in {@code areas.yml}
     * @return the problems of all encounters
     */
    public ConfigProblems validateAll(List<EncounterConfig> encounters, Set<String> areaIds) {
        ConfigProblems problems = new ConfigProblems();
        for (EncounterConfig encounter : encounters) {
            ConfigProblems own = problems.in(encounter.sourceFile(), encounter.getId());
            var context = new EncounterValidationContext(encounter, encounters, areaIds);
            rules.forEach(rule -> rule.validate(context, own));
        }
        return problems;
    }
}
