package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

/** Requires the top-level fields of a quest. */
@Component
public class SimpleFieldsRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        QuestConfig quest = context.quest();
        problems.notBlank("id", quest.getId());
        problems.notBlank("name", quest.getName());
        problems.notBlank("description", quest.getDescription());
        problems.check(quest.getQuestType() != null, "questType", "is required");
    }
}
