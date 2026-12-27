package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement;

import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import org.springframework.stereotype.Component;

/**
 * Requires a type for every requirement and rejects the fields of the other types.
 * {@link RequirementValidationRule} checks the fields that belong to the type.
 */
@Component
public class RequirementTypeRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        problems.each("requirements", context.quest().getRequirements(), (path, requirement) -> {
            RequirementType type = requirement.getType();
            if (type == null) {
                problems.add(path + ".type", "is required");
                return;
            }
            String problem = "must not be set for " + type;
            problems.check(type == RequirementType.QUEST || requirement.getQuest() == null, path + ".quest", problem);
            problems.check(type == RequirementType.SKILL || requirement.getSkill() == null, path + ".skill", problem);
            problems.check(type == RequirementType.SKILL || requirement.getLevel() == 0, path + ".level", problem);
            problems.check(type == RequirementType.TALK_TO_NPC || requirement.getNpc() == null, path + ".npc", problem);
        });
    }
}
