package de.htwsaar.stl.questplugin.minecraft.questmenu;

import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.model.SkillType;
import de.htwsaar.stl.questplugin.skills.domain.progression.SkillProgressionService;
import de.htwsaar.stl.questplugin.status.cache.QuestStatusCache;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuestGuiService {

    private final QuestStatusCache statusCache;
    private final QuestService questService;
    private final QuestProgressService progressService;
    private final SkillProgressionService skillService;

    public void renderMenu(QuestGuiMenu menu, UUID player) {

        Map<String, QuestStatus> statuses = statusCache.getAll(player);

        Set<String> completedQuests = statuses
                .entrySet()
                .stream()
                .filter(entry -> entry.getValue() == QuestStatus.COMPLETED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());

        Map<SkillType, Integer> skills = skillService.getSkills(player)
                .stream()
                .collect(Collectors.toMap(
                        Skill::getSkillType,
                        Skill::getAbilityLevel
                ));

        menu.render(
                questService.getAllQuests(),
                statuses,
                progressService.getQuestProgress(player),
                completedQuests,
                skills
        );
    }

    public Quest getQuest(String questName) {
        return questService.getQuest(questName);
    }
}