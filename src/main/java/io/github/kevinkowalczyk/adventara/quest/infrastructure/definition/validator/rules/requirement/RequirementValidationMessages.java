package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.validator.rules.requirement;

import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementType;

/**
 * Contains all validation messages used for quest requirements.
 */
public final class RequirementValidationMessages {

    private RequirementValidationMessages() {
    }

    public static String requirementHasNoType() {
        return "Requirement has no type";
    }

    public static String questRequirementHasNoQuestName() {
        return "Quest requirement has no quest name";
    }

    public static String requiredQuestDoesNotExist(final String questName) {
        return "Required quest \"" + questName + "\" does not exist";
    }

    public static String skillRequirementHasNoSkill() {
        return "Skill requirement has no skill";
    }

    public static String requiredSkillLevelMustBeGreaterThanZero() {
        return "Required skill level must be greater than 0";
    }

    public static String npcRequirementHasNoNpc() {
        return "NPC requirement has no NPC";
    }

    public static String requiredNpcDoesNotExist(final String npcId) {
        return "Required NPC does not exist: " + npcId;
    }

    public static String requirementMustNotDefineQuest(final RequirementType type) {
        return type + " requirement must not define a quest";
    }

    public static String requirementMustNotDefineSkill(final RequirementType type) {
        return type + " requirement must not define a skill";
    }

    public static String requirementMustNotDefineNpc(final RequirementType type) {
        return type + " requirement must not define an NPC";
    }

    public static String requirementMustNotDefineLevel(final RequirementType type) {
        return type + " requirement must not define a level";
    }

    public static String skillRequirementMustDefineSkill() {
        return "SKILL requirement must define a skill";
    }

    public static String skillRequirementMustDefineLevel() {
        return "SKILL requirement must define a level";
    }
}