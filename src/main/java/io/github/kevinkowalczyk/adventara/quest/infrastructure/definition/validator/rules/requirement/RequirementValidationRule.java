package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.RequirementConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.QuestValidationContext;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.ValidationResult;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.QuestValidationRule;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates the values of quest requirements based on their type.
 *
 * <p>Quest requirements must reference an existing quest. Skill requirements
 * must reference a skill and have a positive level. NPC requirements must
 * reference an existing NPC.</p>
 *
 * <p>Structural validation, such as checking whether fields belonging to
 * another requirement type are set, is handled by {@link RequirementTypeRule}.</p>
 */
@Component
public class RequirementValidationRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(
            final QuestValidationContext context) {

        final List<RequirementConfig> requirements =
                context.quest().getRequirements();

        if (CollectionUtils.isEmpty(requirements)) {
            return List.of();
        }

        final List<ValidationResult> errors = new ArrayList<>();

        for (RequirementConfig requirement : requirements) {
            if (requirement.getType() == null) {
                continue;
            }

            switch (requirement.getType()) {
                case QUEST -> validateRequirementConfig(
                        requirement,
                        context,
                        errors
                );

                case SKILL -> validateSkillRequirement(
                        requirement,
                        context,
                        errors
                );

                case TALK_TO_NPC -> validateNpcRequirement(
                        requirement,
                        context,
                        errors
                );
            }
        }

        return errors;
    }

    /**
     * Validates a quest requirement.
     *
     * <p>The quest key must be present and reference an existing quest.</p>
     */
    private void validateRequirementConfig(
            final RequirementConfig requirement,
            final QuestValidationContext context,
            final List<ValidationResult> errors) {

        final String requiredQuest = requirement.getQuest();

        if (StringUtils.isEmpty(requiredQuest)) {
            errors.add(new ValidationResult(
                    context.questKey(),
                    RequirementValidationMessages
                            .questRequirementHasNoQuestName()
            ));
            return;
        }

        check(errors,
                !context.questKeys().contains(requiredQuest),
                context.questKey(),
                RequirementValidationMessages
                        .requiredQuestDoesNotExist(requiredQuest)
        );
    }

    /**
     * Validates a skill requirement.
     *
     * <p>The skill must be present and the required level must be greater
     * than zero.</p>
     */
    private void validateSkillRequirement(
            final RequirementConfig requirement,
            final QuestValidationContext context,
            final List<ValidationResult> errors) {

        check(errors,
                requirement.getSkill() == null,
                context.questKey(),
                RequirementValidationMessages
                        .skillRequirementHasNoSkill()
        );

        final int level = requirement.getLevel();

        check(errors,
                level <= 0,
                context.questKey(),
                RequirementValidationMessages
                        .requiredSkillLevelMustBeGreaterThanZero()
        );
    }

    /**
     * Validates an NPC requirement.
     *
     * <p>The NPC ID must be present and reference an existing NPC.</p>
     */
    private void validateNpcRequirement(
            final RequirementConfig requirement,
            final QuestValidationContext context,
            final List<ValidationResult> errors) {

        final String npcId = requirement.getNpc();

        if (StringUtils.isEmpty(npcId)) {
            errors.add(new ValidationResult(
                    context.questKey(),
                    RequirementValidationMessages
                            .npcRequirementHasNoNpc()
            ));
            return;
        }

        check(errors,
                !context.npcIds().contains(npcId),
                context.questKey(),
                RequirementValidationMessages
                        .requiredNpcDoesNotExist(npcId)
        );
    }

    /**
     * Adds a validation error when the supplied condition is invalid.
     */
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
