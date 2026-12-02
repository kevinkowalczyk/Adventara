package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Validates that unrestricted objectives within a quest have unique target types.
 *
 * <p>Objectives without a target are ignored by this rule and are handled
 * by {@link ObjectivesRule}. Area-scoped objectives are checked independently at runtime.</p>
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

        final Map<TargetIdentity, Long> occurrences = objectives.stream()
                .filter(Objects::nonNull)
                .filter(objective -> objective.getType() != ObjectiveType.DELIVERY)
                .filter(objective -> objective.getArea() == null)
                .filter(objective -> objective.getTarget() != null || objective.getTag() != null)
                .map(this::identity)
                .collect(Collectors.groupingBy(
                        Function.identity(),
                        Collectors.counting()
                ));

        for (ObjectiveConfig objective : objectives) {
            if (objective == null) {
                continue;
            }
            if (objective.getType() == ObjectiveType.DELIVERY || objective.getArea() != null) {
                continue;
            }
            final String target = objective.getTarget();

            if (target == null && objective.getTag() == null) {
                continue;
            }

            check(errors,
                    occurrences.get(identity(objective)) != 1,
                    quest,
                    ObjectiveValidationMessages
                            .objectiveHasNoUniqueTarget(
                                    objective.getTitle()
                            )
            );
        }

        return errors;
    }

    /** Separates actions and distinguishes exact keys from tag membership. */
    private TargetIdentity identity(ObjectiveConfig objective) {
        return new TargetIdentity(objective.getType(), objective.getTarget(), objective.getTag());
    }

    private record TargetIdentity(ObjectiveType type, String target, String tag) {
    }

    /** Adds a quest-scoped error only when the duplicate condition is met. */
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
