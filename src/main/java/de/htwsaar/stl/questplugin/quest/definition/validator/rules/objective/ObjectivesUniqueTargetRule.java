package de.htwsaar.stl.questplugin.quest.definition.validator.rules.objective;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.QuestValidationRule;
import de.htwsaar.stl.questplugin.quest.enums.QuestTargetType;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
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

        final Quest quest = context.quest();
        final List<Objective> objectives = quest.getObjectives();

        if (CollectionUtils.isEmpty(objectives)) {
            return List.of();
        }

        final List<ValidationResult> errors = new ArrayList<>();

        final Map<QuestTargetType, Long> occurrences = objectives.stream()
                .map(Objective::getTarget)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(
                        Function.identity(),
                        Collectors.counting()
                ));

        for (Objective objective : objectives) {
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
            final Quest quest,
            final String message) {

        if (invalid) {
            errors.add(new ValidationResult(
                    quest.getName(),
                    message
            ));
        }
    }
}