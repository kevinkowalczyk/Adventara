package de.htwsaar.stl.adventara.dialogue.domain.model;

import de.htwsaar.stl.adventara.dialogue.domain.model.condition.Condition;
import de.htwsaar.stl.adventara.dialogue.domain.model.condition.ConditionContext;
import de.htwsaar.stl.adventara.dialogue.infrastructure.config.DialogueAction;

import java.util.List;

public record DialogueChoice(
        String text,
        String next,
        String quest,
        String encounter,
        DialogueAction action,
        List<Condition> conditions
) {

    public DialogueChoice {
        conditions = List.copyOf(conditions);
    }

    public DialogueChoice(
            String text,
            String next,
            String quest,
            DialogueAction action,
            List<Condition> conditions
    ) {
        this(text, next, quest, null, action, conditions);
    }

    public DialogueChoice(String text, String next, String quest, DialogueAction action) {
        this(text, next, quest, null, action, List.of());
    }

    public boolean isAvailable(ConditionContext context) {
        return conditions.stream().allMatch(condition -> condition.isMet(context));
    }
}
