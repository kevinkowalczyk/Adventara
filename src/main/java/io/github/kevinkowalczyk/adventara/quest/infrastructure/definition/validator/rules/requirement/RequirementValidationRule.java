package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.definition.ConfigProblems;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Validates the fields that belong to the type of a requirement: an existing quest, a skill with a positive level
 * or an existing NPC. {@link RequirementTypeRule} reports a missing type and fields of other types.
 */
@Component
public class RequirementValidationRule implements QuestValidationRule {

    @Override
    public void validate(QuestValidationContext context, ConfigProblems problems) {
        problems.each("requirements", context.quest().getRequirements(), (path, requirement) -> {
            if (requirement.getType() == null) {
                return;
            }
            switch (requirement.getType()) {
                case QUEST -> validateReference(path + ".quest", requirement.getQuest(), context.questIds(), problems);
                case SKILL -> {
                    problems.check(requirement.getSkill() != null, path + ".skill", "is required");
                    problems.required(path + ".level", requirement.getLevel(), "must be positive", level -> level > 0);
                }
                case TALK_TO_NPC -> validateReference(path + ".npc", requirement.getNpc(), context.npcIds(), problems);
            }
        });
    }

    private static void validateReference(String path, String id, Set<String> known, ConfigProblems problems) {
        if (problems.notBlank(path, id)) {
            problems.check(known.contains(id), path, "does not exist: " + id);
        }
    }
}
