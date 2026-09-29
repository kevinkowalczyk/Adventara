package de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.name;

import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.ValidationResult;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Validates that every quest has a unique, non-empty name.
 *
 * <p>Quest names are compared case-sensitively.</p>
 */
@Component
public class UniqueNameRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(final QuestValidationContext context) {

        final QuestConfig quest = context.quest();

        if (StringUtils.isEmpty(quest.getName())) {
            return List.of();
        }

        final long occurrences = context.allQuests().stream()
                .filter(q -> Strings.CS.equals(q.getName(), quest.getName()))
                .count();

        if (occurrences != 1) {
            return List.of(new ValidationResult(
                    quest.getName(),
                    QuestValidationMessages.questHasNoUniqueName()
            ));
        }

        return List.of();
    }
}
