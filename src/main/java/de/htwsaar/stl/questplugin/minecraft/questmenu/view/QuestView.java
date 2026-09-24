package de.htwsaar.stl.questplugin.minecraft.questmenu.view;

import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.requirement.RequirementContext;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;

import java.util.Map;

public record QuestView(
        Quest quest,
        QuestStatus status,
        Map<String, Integer> progress,
        RequirementContext requirementContext,
        Map<String, String> npcDisplayNames) {
}