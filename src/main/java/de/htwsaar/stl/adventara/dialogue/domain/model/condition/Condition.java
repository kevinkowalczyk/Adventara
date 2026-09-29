package de.htwsaar.stl.adventara.dialogue.domain.model.condition;

public sealed interface Condition permits QuestCondition, SkillCondition {

    boolean isMet(ConditionContext context);

}
