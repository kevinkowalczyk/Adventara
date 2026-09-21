package de.htwsaar.stl.questplugin.quest.definition.validator.rules.requirement;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.QuestValidationRule;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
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

        final Quest quest = context.quest();
        final List<Requirement> requirements = quest.getRequirements();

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