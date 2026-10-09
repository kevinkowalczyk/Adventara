package de.htwsaar.stl.adventara.dialogue.domain.model.condition;

public sealed interface Condition permits QuestCondition, SkillCondition, EncounterCondition {

    boolean isMet(ConditionContext context);

}
