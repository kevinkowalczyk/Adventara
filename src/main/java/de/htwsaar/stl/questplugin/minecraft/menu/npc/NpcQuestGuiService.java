package de.htwsaar.stl.questplugin.minecraft.menu.npc;

import de.htwsaar.stl.questplugin.minecraft.menu.view.QuestView;
import de.htwsaar.stl.questplugin.npc.NpcDefinition;
import de.htwsaar.stl.questplugin.npc.NpcRepository;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.model.RequirementContext;
import de.htwsaar.stl.questplugin.quest.model.RequirementType;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.skills.domain.model.Skill;
import de.htwsaar.stl.questplugin.skills.domain.progression.SkillProgressionService;
import de.htwsaar.stl.questplugin.status.cache.QuestStatusCache;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NpcQuestGuiService {

    private final NpcRepository npcRepository;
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
                .map(quest -> buildView(quest, Map.of(), context))
                .toList();

        menu.render(offers);
    }

    private QuestView buildView(Quest quest, Map<String, Integer> progress, RequirementContext context) {
        Map<String, String> npcNames = quest.getRequirements().stream()
                .filter(r -> r.getType() == RequirementType.TALK_TO_NPC)
                .map(Requirement::getNpc)
                .distinct()
                .collect(Collectors.toMap(
                        Function.identity(),
                        id -> npcRepository.find(id)
                                .map(NpcDefinition::getDisplayName)
                                .orElse(id)
                ));

        return new QuestView(quest, QuestStatus.LOCKED, progress, context, npcNames);
    }
}