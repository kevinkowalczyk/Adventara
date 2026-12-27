package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/** Requires unique quest names, compared case-sensitively. {@link SimpleFieldsRule} reports a missing name. */
@Component
public class UniqueNameRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        String name = context.quest().getName();
        if (StringUtils.isBlank(name)) {
            return;
        }
        long occurrences = context.allQuests().stream().filter(quest -> name.equals(quest.getName())).count();
        problems.check(occurrences == 1, "name", "is used by more than one quest: " + name);
    }
}
