package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

/** Only kills can be restricted to an area, which must be defined in {@code areas.yml}. */
@Component
public class AreaReferenceRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        problems.eachEntry("objectives", context.quest().getObjectives(), (path, key, objective) -> {
            String area = objective.getArea();
            if (area == null) {
                return;
            }
            // Only kills have a position that can restrict the progress.
            problems.check(objective.getType() == ObjectiveType.ENTITY_KILL, path + ".area",
                    "is only supported for ENTITY_KILL");
            if (problems.notBlank(path + ".area", area)) {
                problems.check(context.areaIds().contains(area), path + ".area", "does not exist: " + area);
            }
        });
    }
}
