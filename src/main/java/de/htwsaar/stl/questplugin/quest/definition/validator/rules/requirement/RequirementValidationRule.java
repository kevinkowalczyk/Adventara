package de.htwsaar.stl.questplugin.quest.definition.validator.rules.requirement;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.QuestValidationRule;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.*;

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

        final List<Requirement> requirements =
                context.quest().getRequirements();

        if (CollectionUtils.isEmpty(requirements)) {
            return List.of();
        }

        final List<ValidationResult> errors = new ArrayList<>();

        for (Requirement requirement : requirements) {
            if (requirement.getType() == null) {
                continue;
            }

            switch (requirement.getType()) {
                case QUEST -> validateQuestRequirement(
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
     * <p>The quest name must be present and reference an existing quest.</p>
     */
    private void validateQuestRequirement(
            final Requirement requirement,
            final QuestValidationContext context,
            final List<ValidationResult> errors) {

        final String requiredQuest = requirement.getQuest();

        if (StringUtils.isEmpty(requiredQuest)) {
            errors.add(new ValidationResult(
                    context.questName(),
                    RequirementValidationMessages
                            .questRequirementHasNoQuestName()
            ));
            return;
        }

        check(errors,
                !context.questNames().contains(requiredQuest),
                context.questName(),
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
            final Requirement requirement,
            final QuestValidationContext context,
            final List<ValidationResult> errors) {

        check(errors,
                requirement.getSkill() == null,
                context.questName(),
                RequirementValidationMessages
                        .skillRequirementHasNoSkill()
        );

        final int level = requirement.getLevel();

        check(errors,
                level <= 0,
                context.questName(),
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
            final Requirement requirement,
            final QuestValidationContext context,
            final List<ValidationResult> errors) {

        final String npcId = requirement.getNpc();

        if (StringUtils.isEmpty(npcId)) {
            errors.add(new ValidationResult(
                    context.questName(),
                    RequirementValidationMessages
                            .npcRequirementHasNoNpc()
            ));
            return;
        }

        check(errors,
                !context.npcIds().contains(npcId),
                context.questName(),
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