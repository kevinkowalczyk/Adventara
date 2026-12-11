package io.github.kevinkowalczyk.adventara.dialogue.domain.model;

import io.github.kevinkowalczyk.adventara.encounters.domain.model.EncounterId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.Condition;
import io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition.ConditionContext;

import java.util.List;

public record DialogueChoice(
        String text,
        String next,
        QuestId quest,
        EncounterId encounter,
        DialogueAction action,
        List<Condition> conditions
) {

    public DialogueChoice {
        conditions = List.copyOf(conditions);
    }

    public DialogueChoice(
            String text,
            String next,
            QuestId quest,
            DialogueAction action,
            List<Condition> conditions
    ) {
        this(text, next, quest, null, action, conditions);
    }

    public DialogueChoice(String text, String next, QuestId quest, DialogueAction action) {
        this(text, next, quest, null, action, List.of());
    }

    public boolean isAvailable(ConditionContext context) {
        return conditions.stream().allMatch(condition -> condition.isMet(context));
    }
}
