package de.htwsaar.stl.adventara.quest.bukkit.menu.view;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.RequirementContext;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Immutable quest card data prepared for a menu renderer. */
public record QuestView(
        Quest quest,
        QuestStatus status,
        Map<String, Integer> progress,
        RequirementContext requirementContext,
        Map<String, String> npcDisplayNames,
        Optional<String> journalActionText) {

    public QuestView {
        Objects.requireNonNull(quest, "quest");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(progress, "progress");
        Objects.requireNonNull(requirementContext, "requirementContext");
        Objects.requireNonNull(npcDisplayNames, "npcDisplayNames");
        Objects.requireNonNull(journalActionText, "journalActionText");
        progress = Map.copyOf(progress);
        npcDisplayNames = Map.copyOf(npcDisplayNames);
    }

    public QuestView withJournalActionText(Optional<String> actionText) {
        Objects.requireNonNull(actionText, "actionText");
        return new QuestView(quest, status, progress, requirementContext, npcDisplayNames,
                actionText);
    }
}
