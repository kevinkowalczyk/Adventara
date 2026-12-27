package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.name;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

/** A quest without {@code category} needs objectives that all belong to the same one. */
@Component
public class CategoryRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        var quest = context.quest();
        if (quest.getCategory() != null) {
            return;
        }
        var categories = quest.objectiveCategories();
        problems.check(categories.size() <= 1, "category",
                "is required because the objectives belong to different categories " + categories
                        + "; set it to the one the quest should be listed under");
    }
}
