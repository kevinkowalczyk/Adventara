package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequiresConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

/** Required quests must exist and required skill levels must be positive. */
@Component
public class RequiresRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        RequiresConfig requires = context.quest().getRequires();
        if (requires == null) {
            return;
        }
        problems.each("requires.quests", requires.getQuests(), (path, quest) -> {
            if (problems.notBlank(path, quest)) {
                problems.check(context.questIds().contains(quest), path, "does not exist: " + quest);
            }
        });
        problems.eachEntry("requires.skills", requires.getSkills(), (path, skill, level) ->
                problems.required(path, level, "must be positive", value -> value > 0));
    }
}
