package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates basic quest properties such as name, description and quest type.
 *
 * <p>Ensures that all required top-level quest fields are present.</p>
 */
@Component
public class SimpleFieldsRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(
            final QuestValidationContext context) {

        final QuestConfig quest = context.quest();
        final List<ValidationResult> errors = new ArrayList<>();

        check(errors,
                StringUtils.isEmpty(quest.getId()),
                quest,
                QuestValidationMessages.questIdIsEmpty()
        );

        check(errors,
                StringUtils.isEmpty(quest.getName()),
                quest,
                QuestValidationMessages.questNameIsEmpty()
        );

        check(errors,
                StringUtils.isEmpty(quest.getDescription()),
                quest,
                QuestValidationMessages.questDescriptionIsEmpty()
        );

        check(errors,
                quest.getQuestType() == null,
                quest,
                QuestValidationMessages.questHasNoType()
        );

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
