package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequirementConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;

/** Allows at most one NPC requirement per quest. */
@Component
public class UniqueNpcRequirementRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        List<RequirementConfig> requirements = context.quest().getRequirements();
        if (requirements == null) {
            return;
        }
        long npcRequirements = requirements.stream()
                .filter(Objects::nonNull)
                .filter(requirement -> requirement.getNpc() != null)
                .count();
        problems.check(npcRequirements <= 1, "requirements", "must not name more than one NPC");
    }
}
