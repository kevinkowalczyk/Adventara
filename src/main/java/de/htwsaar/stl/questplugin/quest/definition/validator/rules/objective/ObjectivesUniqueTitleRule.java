package de.htwsaar.stl.questplugin.quest.definition.validator.rules.objective;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.QuestValidationRule;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Validates that each objective within a quest has a unique title.
 *
 * <p>Objectives without a title are ignored by this rule and are handled
 * by {@link ObjectivesRule}. Titles are compared case-sensitively.</p>
 */
@Component
public class ObjectivesUniqueTitleRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(
            final QuestValidationContext context) {

        final Quest quest = context.quest();
        final List<Objective> objectives = quest.getObjectives();

        if (CollectionUtils.isEmpty(objectives)) {
            return List.of();
        }

        final List<ValidationResult> errors = new ArrayList<>();

        final Map<String, Long> occurrences = objectives.stream()
                .map(Objective::getTitle)
                .filter(StringUtils::isNotEmpty)
                .collect(Collectors.groupingBy(
                        Function.identity(),
                        Collectors.counting()
                ));

        for (Objective objective : objectives) {
            final String title = objective.getTitle();

            if (StringUtils.isEmpty(title)) {
                continue;
            }

            check(errors,
                    occurrences.get(title) != 1,
                    quest,
                    ObjectiveValidationMessages
                            .objectiveHasNoUniqueTitle(title)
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