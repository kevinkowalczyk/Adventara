package de.htwsaar.stl.questplugin.minecraft.menu.npc;

import de.htwsaar.stl.questplugin.minecraft.menu.view.QuestView;
import de.htwsaar.stl.questplugin.quest.model.RequirementContext;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.progression.SkillProgressionService;
import de.htwsaar.stl.questplugin.status.cache.QuestStatusCache;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NpcQuestGuiService {

    private final QuestStatusCache statusCache;
    private final QuestService questService;
    private final SkillProgressionService skillService;

    public void renderMenu(NpcQuestGuiMenu menu, UUID player) {
        String npcId = menu.getNpcId();

        Map<String, QuestStatus> statuses = statusCache.getAll(player);

        Set<String> completedQuests = statuses.entrySet().stream()
                .filter(e -> e.getValue() == QuestStatus.COMPLETED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());

        List<Skill> skills = skillService.getSkills(player);

        RequirementContext context = new RequirementContext(
                completedQuests,
                skills,
                Optional.of(npcId)
        );

        List<QuestView> offers = questService.getQuestsForNpc(npcId).stream()
                .filter(quest -> statuses.get(quest.getName()) == QuestStatus.LOCKED)
                .filter(quest -> quest.getRequirements().stream()
                        .allMatch(req -> req.isMet(context)))
                .map(quest -> new QuestView(quest, QuestStatus.LOCKED, Map.of(), context))
                .toList();

        menu.render(offers);
    }
}