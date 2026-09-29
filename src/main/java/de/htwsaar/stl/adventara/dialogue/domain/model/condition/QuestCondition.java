package de.htwsaar.stl.adventara.dialogue.domain.model.condition;

import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Objects;

public record QuestCondition(String quest, QuestStatus status) implements Condition {

    public QuestCondition {
        Objects.requireNonNull(quest);
        Objects.requireNonNull(status);
    }

    @Override
    public boolean isMet(ConditionContext context) {
        return context.questStatuses().getOrDefault(quest, QuestStatus.LOCKED) == this.status;
    }

}
