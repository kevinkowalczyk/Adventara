package io.github.kevinkowalczyk.adventara.quest.domain.model.requirement;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.Objects;

public record CompletedQuestRequirement(QuestId quest) implements Requirement {

    public CompletedQuestRequirement {
        Objects.requireNonNull(quest);
    }

    @Override
    public boolean isMet(RequirementContext context) {
        return context.completedQuests().contains(quest);
    }
}
