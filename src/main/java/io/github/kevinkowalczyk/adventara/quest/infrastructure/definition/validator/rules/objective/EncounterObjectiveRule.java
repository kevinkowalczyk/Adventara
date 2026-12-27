package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.encounters.application.port.inbound.EncounterCatalogQuery;
import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/** A {@code COMPLETE_ENCOUNTER} objective must reference a configured encounter. */
@Component
@RequiredArgsConstructor
public class EncounterObjectiveRule implements QuestValidationRule {

    private final EncounterCatalogQuery encounterCatalog;

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        Set<String> knownEncounters = encounterCatalog.encounterIds().stream()
                .map(EncounterId::value)
                .collect(Collectors.toUnmodifiableSet());
        problems.eachEntry("objectives", context.quest().getObjectives(), (path, key, objective) -> {
            String encounter = objective.getEncounter();
            if (objective.getType() == ObjectiveType.COMPLETE_ENCOUNTER && StringUtils.isNotBlank(encounter)) {
                problems.check(knownEncounters.contains(encounter), path + ".encounter",
                        "does not exist: " + encounter);
            }
        });
    }
}
