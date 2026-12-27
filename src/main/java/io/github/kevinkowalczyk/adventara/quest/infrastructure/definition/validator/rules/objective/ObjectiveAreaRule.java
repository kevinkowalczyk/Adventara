package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.AreaCenterConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.AreaConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

/** Validates optional horizontal kill areas before domain mapping. */
@Component
public class ObjectiveAreaRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        problems.each("objectives", context.quest().getObjectives(), (path, objective) -> {
            if (objective.getArea() != null) {
                // Only kills have a position that can restrict the progress.
                problems.check(objective.getType() == ObjectiveType.ENTITY_KILL, path + ".area",
                        "is only supported for ENTITY_KILL");
                validateArea(path + ".area", objective.getArea(), problems);
            }
        });
    }

    private static void validateArea(String path, AreaConfig area, ConfigProblems problems) {
        problems.notBlank(path + ".world", area.getWorld());
        AreaCenterConfig center = area.getCenter();
        if (center == null) {
            problems.add(path + ".center", "is required");
        } else {
            problems.required(path + ".center.x", center.getX(), "must be finite", x -> true);
            problems.required(path + ".center.z", center.getZ(), "must be finite", z -> true);
        }
        problems.required(path + ".radius", area.getRadius(), "must be finite and positive", radius -> radius > 0);
    }
}
