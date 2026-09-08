package de.htwsaar.stl.questplugin.quest.definition.validator.rules.requirement;

import de.htwsaar.stl.questplugin.quest.definition.validator.QuestValidationContext;
import de.htwsaar.stl.questplugin.quest.definition.validator.ValidationResult;
import de.htwsaar.stl.questplugin.quest.definition.validator.rules.QuestValidationRule;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.*;

/**
 * Validates quest requirements and their referenced entities.
 *
 * <p>Referenced quests and NPCs must exist. Skill requirements must have
 * a positive required level.</p>
 */
@Component
public class RequirementValidationRule implements QuestValidationRule {

    @Override
    public List<ValidationResult> validate(
            final QuestValidationContext context) {

        final Quest quest = context.quest();
        final List<Requirement> requirements = quest.getRequirements();

        if (CollectionUtils.isEmpty(requirements)) {
            return List.of();
        }

        final List<ValidationResult> errors = new ArrayList<>();

        for (Requirement requirement : requirements) {

            validateQuestRequirement(
                    requirement,
                    context,
                    errors
            );

            validateSkillRequirement(
                    requirement,
                    context,
                    errors
            );

            validateNpcRequirement(
                    requirement,
                    context,
                    errors
            );
        }

        return errors;
    }

    /**
     * Validates a requirement referencing another quest.
     */
    private void validateQuestRequirement(
            final Requirement requirement,
            final QuestValidationContext context,
            final List<ValidationResult> errors) {

        final String requiredQuest = requirement.getQuest();

        if (requiredQuest == null) {
            return;
        }

        check(errors,
                StringUtils.isEmpty(requiredQuest),
                context.quest(),
                "The quest has a null or empty required quest"
        );

        check(errors,
                !context.questNames().contains(requiredQuest),
                context.quest(),
                "Required quest \"" + requiredQuest + "\" does not exist"
        );
    }

    /**
     * Validates a requirement referencing a skill.
     */
    private void validateSkillRequirement(
            final Requirement requirement,
            final QuestValidationContext context,
            final List<ValidationResult> errors) {

        final SkillType skill = requirement.getSkill();

        if (skill == null) {
            return;
        }

        check(errors,
                requirement.getLevel() <= 0,
                context.quest(),
                "Required skill level must be greater than 0"
        );
    }

    /**
     * Validates a requirement referencing an NPC.
     */
    private void validateNpcRequirement(
            final Requirement requirement,
            final QuestValidationContext context,
            final List<ValidationResult> errors) {

        final String npcId = requirement.getNpc();

        if (npcId == null) {
            return;
        }

        check(errors,
                !context.npcIds().contains(npcId),
                context.quest(),
                "Required NPC does not exist: " + npcId
        );
    }

    /**
     * Adds a validation error when the supplied condition is invalid.
     */
    private void check(
            final List<ValidationResult> errors,
            final boolean invalid,
            final Quest quest,
            final String message) {

        if (invalid) {
            errors.add(new ValidationResult(
                    quest.getName(),
                    message
            ));
        }
    }
}