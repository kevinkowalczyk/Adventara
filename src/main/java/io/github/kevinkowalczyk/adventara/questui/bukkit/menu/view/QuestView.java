package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;

import java.util.Map;
import java.util.Objects;

/** Immutable quest card data prepared for a menu renderer. */
public record QuestView(
        Quest quest,
        QuestStatus status,
        Map<ObjectiveKey, Integer> progress,
        RequirementContext requirementContext,
        Map<NpcId, String> npcDisplayNames) {

    public QuestView {
        Objects.requireNonNull(quest, "quest");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(progress, "progress");
        Objects.requireNonNull(requirementContext, "requirementContext");
        Objects.requireNonNull(npcDisplayNames, "npcDisplayNames");
        progress = Map.copyOf(progress);
        npcDisplayNames = Map.copyOf(npcDisplayNames);
    }
}
