package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.objective;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.ObjectiveConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Validates that each objective within a quest has a unique key.
 *
 * <p>Objectives without a title are ignored by this rule and are handled
 * by {@link ObjectivesRule}. Titles are compared case-sensitively.</p>
 */
@Component
public class ObjectivesUniqueKeyRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(
            final QuestValidationContext context) {

        final QuestConfig quest = context.quest();
        final List<ObjectiveConfig> objectives = quest.getObjectives();

        if (CollectionUtils.isEmpty(objectives)) {
            return List.of();
        }

        final List<ValidationResult> errors = new ArrayList<>();

        final Map<String, Long> occurrences = objectives.stream()
                .filter(Objects::nonNull)
                .map(ObjectiveConfig::getKey)
                .filter(StringUtils::isNotEmpty)
                .collect(Collectors.groupingBy(
                        Function.identity(),
                        Collectors.counting()
                ));

        for (ObjectiveConfig objective : objectives) {
            if (objective == null) {
                continue;
            }
            final String key = objective.getKey();

            if (StringUtils.isEmpty(key)) {
                continue;
            }

            check(errors,
                    occurrences.get(key) != 1,
                    quest,
                    ObjectiveValidationMessages
                            .objectiveHasNoUniqueTitle(key)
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
