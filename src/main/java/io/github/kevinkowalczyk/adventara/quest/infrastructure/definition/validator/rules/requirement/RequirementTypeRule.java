package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement;

import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementType;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequirementConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates the structural consistency of quest requirements.
 *
 * <p>A requirement must define exactly one requirement type and may only
 * contain fields that belong to that type.</p>
 *
 * <ul>
 *     <li>QUEST requires a quest name and must not define a skill, NPC or level.</li>
 *     <li>SKILL requires a skill and level and must not define a quest or NPC.</li>
 *     <li>TALK_TO_NPC requires an NPC and must not define a quest, skill or level.</li>
 * </ul>
 */
@Component
public class RequirementTypeRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(final QuestValidationContext context) {

        final QuestConfig quest = context.quest();
        final List<RequirementConfig> requirements = quest.getRequirements();

        if (CollectionUtils.isEmpty(requirements)) {
            return List.of();
        }

        final List<ValidationResult> errors = new ArrayList<>();

        for (RequirementConfig requirement : requirements) {
            validateRequirement(requirement, quest.getName(), errors);
        }

        return errors;
    }

    private void validateRequirement(
            final RequirementConfig requirement,
            final String questName,
            final List<ValidationResult> errors) {

        if (requirement.getType() == null) {
            errors.add(new ValidationResult(
                    questName,
                    RequirementValidationMessages.requirementHasNoType()
            ));
            return;
        }

        switch (requirement.getType()) {
            case QUEST -> validateRequirementConfig(
                    requirement,
                    questName,
                    errors
            );

            case SKILL -> validateSkillRequirement(
                    requirement,
                    questName,
                    errors
            );

            case TALK_TO_NPC -> validateNpcRequirement(
                    requirement,
                    questName,
                    errors
            );
        }
    }

    private void validateRequirementConfig(
            final RequirementConfig requirement,
            final String questName,
            final List<ValidationResult> errors) {

        check(errors,
                requirement.getSkill() != null,
                questName,
                RequirementValidationMessages
                        .requirementMustNotDefineSkill(RequirementType.QUEST)
        );

        check(errors,
                requirement.getNpc() != null,
                questName,
                RequirementValidationMessages
                        .requirementMustNotDefineNpc(RequirementType.QUEST)
        );

        check(errors,
                requirement.getLevel() != 0,
                questName,
                RequirementValidationMessages
                        .requirementMustNotDefineLevel(RequirementType.QUEST)
        );
    }

    private void validateSkillRequirement(
            final RequirementConfig requirement,
            final String questName,
            final List<ValidationResult> errors) {

        check(errors,
                requirement.getQuest() != null,
                questName,
                RequirementValidationMessages
                        .requirementMustNotDefineQuest(RequirementType.SKILL)
        );

        check(errors,
                requirement.getNpc() != null,
                questName,
                RequirementValidationMessages
                        .requirementMustNotDefineNpc(RequirementType.SKILL)
        );

        check(errors,
                requirement.getSkill() == null,
                questName,
                RequirementValidationMessages
                        .skillRequirementMustDefineSkill()
        );

        check(errors,
                requirement.getLevel() <= 0,
                questName,
                RequirementValidationMessages
                        .skillRequirementMustDefineLevel()
        );
    }

    private void validateNpcRequirement(
            final RequirementConfig requirement,
            final String questName,
            final List<ValidationResult> errors) {

        check(errors,
                requirement.getQuest() != null,
                questName,
                RequirementValidationMessages
                        .requirementMustNotDefineQuest(
                                RequirementType.TALK_TO_NPC
                        )
        );

        check(errors,
                requirement.getSkill() != null,
                questName,
                RequirementValidationMessages
                        .requirementMustNotDefineSkill(
                                RequirementType.TALK_TO_NPC
                        )
        );

        check(errors,
                requirement.getLevel() != 0,
                questName,
                RequirementValidationMessages
                        .requirementMustNotDefineLevel(
                                RequirementType.TALK_TO_NPC
                        )
        );
    }

    private void check(
            final List<ValidationResult> errors,
            final boolean invalid,
            final String questName,
            final String message) {

        if (invalid) {
            errors.add(new ValidationResult(
                    questName,
                    message
            ));
        }
    }
}
