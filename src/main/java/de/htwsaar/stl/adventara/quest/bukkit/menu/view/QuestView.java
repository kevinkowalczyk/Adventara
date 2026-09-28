package de.htwsaar.stl.adventara.quest.bukkit.menu.view;

import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.RequirementContext;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;

import java.util.Map;

public record QuestView(
        Quest quest,
        QuestStatus status,
        Map<String, Integer> progress,
        RequirementContext requirementContext,
        Map<String, String> npcDisplayNames) {
}