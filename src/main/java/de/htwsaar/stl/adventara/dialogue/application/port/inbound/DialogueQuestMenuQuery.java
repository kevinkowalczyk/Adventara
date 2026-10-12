package de.htwsaar.stl.adventara.dialogue.application.port.inbound;

import de.htwsaar.stl.adventara.dialogue.domain.model.condition.ConditionContext;

/** Reads whether the selected NPC conversation offers access to its quest menu. */
public interface DialogueQuestMenuQuery {

    /** Uses the caller's snapshot and follows visible navigation without predicting action effects. */
    boolean isReachable(ConditionContext context, String npcId);
}
