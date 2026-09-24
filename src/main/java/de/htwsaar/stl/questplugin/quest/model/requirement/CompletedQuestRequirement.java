package de.htwsaar.stl.questplugin.quest.model.requirement;

import java.util.Objects;

public record CompletedQuestRequirement(String quest) implements Requirement {

    public CompletedQuestRequirement {
        Objects.requireNonNull(quest);
    }

    @Override
    public boolean isMet(RequirementContext context) {
        return context.completedQuests().contains(quest);
    }
}
