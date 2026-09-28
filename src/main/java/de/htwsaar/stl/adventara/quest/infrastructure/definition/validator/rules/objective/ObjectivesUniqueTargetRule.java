package de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.objective;

import de.htwsaar.stl.adventara.quest.domain.enums.QuestTargetType;
import de.htwsaar.stl.adventara.quest.domain.model.objective.ObjectiveType;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.ValidationResult;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Validates that each objective within a quest has a unique target type.
 *
 * <p>Objectives without a target are ignored by this rule and are handled
 * by {@link ObjectivesRule}.</p>
 */
@Component
public class ObjectivesUniqueTargetRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(
            final QuestValidationContext context) {

        final QuestConfig quest = context.quest();
        final List<ObjectiveConfig> objectives = quest.getObjectives();

        if (CollectionUtils.isEmpty(objectives)) {
            return List.of();
        }

        final List<ValidationResult> errors = new ArrayList<>();

        final Map<QuestTargetType, Long> occurrences = objectives.stream()
                .filter(objective -> objective.getType() != ObjectiveType.DELIVERY)
                .map(ObjectiveConfig::getTarget)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(
                        Function.identity(),
                        Collectors.counting()
                ));

        for (ObjectiveConfig objective : objectives) {
            if (objective.getType() == ObjectiveType.DELIVERY) {
                continue;
            }
            final QuestTargetType target = objective.getTarget();

            if (target == null) {
                continue;
            }

            check(errors,
                    occurrences.get(target) != 1,
                    quest,
                    ObjectiveValidationMessages
                            .objectiveHasNoUniqueTarget(
                                    objective.getTitle()
                            )
            );
        }

        return errors;
    }

    private void check(
            final List<ValidationResult> errors,
            final boolean invalid,
            final QuestConfig quest,
            final String message) {

        if (invalid) {
            errors.add(new ValidationResult(
                    quest.getName(),
                    message
            ));
        }
    }
}
