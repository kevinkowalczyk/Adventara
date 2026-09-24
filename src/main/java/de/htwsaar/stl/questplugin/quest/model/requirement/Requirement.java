package de.htwsaar.stl.questplugin.quest.model.requirement;

/** A validated condition for unlocking a quest. */
public sealed interface Requirement permits CompletedQuestRequirement, SkillLevelRequirement, TalkToNpcRequirement {

    boolean isMet(RequirementContext context);

}
