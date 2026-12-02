package io.github.kevinkowalczyk.adventara.quest.domain.model.requirement;

/** A validated condition for unlocking a quest. */
public sealed interface Requirement permits CompletedQuestRequirement, SkillLevelRequirement, TalkToNpcRequirement {

    boolean isMet(RequirementContext context);

}
