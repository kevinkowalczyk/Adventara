package de.htwsaar.stl.questplugin.minecraft.questmenu.view;

import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;

import java.util.Map;
import java.util.Set;

public record QuestView(Quest quest,
                        QuestStatus status,
                        Map<String, Integer> progress,
                        Set<String> completedQuests,
                        Map<SkillType, Integer> skillLevels) {
}