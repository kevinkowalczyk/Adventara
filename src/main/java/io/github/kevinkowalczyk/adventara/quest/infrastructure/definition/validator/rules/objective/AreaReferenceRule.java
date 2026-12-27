package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

/** Only kills and location visits use an area, which must be defined in {@code areas.yml}. */
@Component
public class AreaReferenceRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        problems.eachEntry("objectives", context.quest().getObjectives(), (path, key, objective) -> {
            String area = objective.getArea();
            if (area == null) {
                return;
            }
            // Only kills and visits have a position evaluated against an area.
            problems.check(
                    objective.getType() == ObjectiveType.ENTITY_KILL
                            || objective.getType() == ObjectiveType.VISIT_LOCATION,
                    path + ".area",
                    "is only supported for ENTITY_KILL and VISIT_LOCATION");
            if (problems.notBlank(path + ".area", area)) {
                problems.check(context.areaIds().contains(area), path + ".area", "does not exist: " + area);
            }
        });
    }
}
