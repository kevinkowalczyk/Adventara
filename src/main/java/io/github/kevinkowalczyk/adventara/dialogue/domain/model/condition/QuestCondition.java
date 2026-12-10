package io.github.kevinkowalczyk.adventara.dialogue.domain.model.condition;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Objects;
import java.util.Set;

/** Met while the quest has one of the given statuses; a missing quest counts as locked. */
public record QuestCondition(QuestId quest, Set<QuestStatus> statuses) implements Condition {

    public QuestCondition {
        Objects.requireNonNull(quest);
        statuses = Set.copyOf(statuses);
        if (statuses.isEmpty()) {
            throw new IllegalArgumentException("statuses must not be empty");
        }
    }

    public QuestCondition(QuestId quest, QuestStatus status) {
        this(quest, Set.of(Objects.requireNonNull(status)));
    }

    @Override
    public boolean isMet(ConditionContext context) {
        return statuses.contains(context.questStatuses().getOrDefault(quest, QuestStatus.LOCKED));
    }

}
