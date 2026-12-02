package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.AreaConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.AreaCenterConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** Validates optional horizontal kill areas before domain mapping. */
@Component
public class ObjectiveAreaRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(QuestValidationContext context) {
        List<ValidationResult> errors = new ArrayList<>();
        if (context.quest().getObjectives() == null) {
            return errors;
        }
        for (ObjectiveConfig objective : context.quest().getObjectives()) {
            if (objective == null || objective.getArea() == null) {
                continue;
            }
            validateArea(context, objective, errors);
        }
        return errors;
    }

    private void validateArea(
            QuestValidationContext context,
            ObjectiveConfig objective,
            List<ValidationResult> errors
    ) {
        String field = "Objective '" + objective.getKey() + "': area";
        AreaConfig area = objective.getArea();
        if (!supportsArea(objective)) {
            addError(context, errors, field + " is only supported for entity kill targets");
        }
        if (area.getWorld() == null || area.getWorld().isBlank()) {
            addError(context, errors, field + ".world must not be blank");
        }
        validateCenter(context, errors, field + ".center", area.getCenter());
        if (area.getRadius() == null || !Double.isFinite(area.getRadius())
                || area.getRadius() <= 0) {
            addError(context, errors, field + ".radius must be a finite positive number");
        }
    }

    /** Only entity kill objectives can restrict progress by a death position. */
    private boolean supportsArea(ObjectiveConfig objective) {
        return objective.getType() == ObjectiveType.ENTITY_KILL;
    }

    private void validateCenter(QuestValidationContext context, List<ValidationResult> errors,
                                String field, AreaCenterConfig center) {
        if (center == null) {
            addError(context, errors, field + " must define x and z");
            return;
        }
        validateCoordinate(context, errors, field + ".x", center.getX());
        validateCoordinate(context, errors, field + ".z", center.getZ());
    }

    private void validateCoordinate(QuestValidationContext context, List<ValidationResult> errors,
                                    String field, Double coordinate) {
        if (coordinate == null || !Double.isFinite(coordinate)) {
            addError(context, errors, field + " must be a finite number");
        }
    }

    private void addError(QuestValidationContext context, List<ValidationResult> errors,
                          String message) {
        errors.add(new ValidationResult(context.quest().getName(), message));
    }
}
