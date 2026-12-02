package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequirementConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.List;

/**
 * Validates that a quest has at most one NPC requirement.
 *
 * <p>A quest may contain zero or one NPC requirement, but multiple
 * requirements referencing an NPC are not allowed.</p>
 */
@Component
public class UniqueNpcRequirementRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(final QuestValidationContext context) {

        final QuestConfig quest = context.quest();
        final List<RequirementConfig> requirements = quest.getRequirements();

        if (CollectionUtils.isEmpty(requirements)) {
            return List.of();
        }

        final long npcRequirementCount = requirements.stream()
                .filter(requirement -> requirement.getNpc() != null)
                .count();

        if (npcRequirementCount > 1) {
            return List.of(new ValidationResult(
                    quest.getName(),
                    "Quest has more than one NPC requirement"
            ));
        }

        return List.of();
    }
}
