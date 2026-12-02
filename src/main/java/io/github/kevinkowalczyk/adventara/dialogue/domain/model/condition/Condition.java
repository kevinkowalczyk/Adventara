package io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition;

public sealed interface Condition permits QuestCondition, SkillCondition, EncounterCondition {

    boolean isMet(ConditionContext context);

}
