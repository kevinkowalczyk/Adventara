package de.htwsaar.stl.questplugin.npc.bukkit.menu;

import de.htwsaar.stl.questplugin.minecraft.questmenu.view.QuestView;
import de.htwsaar.stl.questplugin.npc.NpcDefinition;
import de.htwsaar.stl.questplugin.npc.NpcRepository;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.model.RequirementContext;
import de.htwsaar.stl.questplugin.quest.model.RequirementType;
import de.htwsaar.stl.questplugin.quest.service.QuestService;
import de.htwsaar.stl.questplugin.campaign.infrastructure.service.PlayerQuestScopeService;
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

    private final QuestProgressService progressService;
    private final NpcRepository npcRepository;
    private final QuestStatusCache statusCache;
    private final QuestService questService;
    private final PlayerQuestScopeService questScopeService;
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

        Map<String, QuestProgress> progress = progressService.getQuestProgress(player);
        Set<String> visibleQuestKeys = questScopeService.getCurrentQuestNames(player);

        Map<String, Quest> npcQuests = new LinkedHashMap<>();
        questService.getEligibleOffers(npcId)
                .forEach(quest -> npcQuests.put(quest.getId(), quest));
        questService.getDeliveryQuests(npcId).stream()
                .filter(quest -> {
                    QuestStatus status = statuses.getOrDefault(quest.getId(), QuestStatus.LOCKED);
                    return status == QuestStatus.ACTIVE || status == QuestStatus.READY;
                })
                .forEach(quest -> npcQuests.putIfAbsent(quest.getId(), quest));

        List<QuestView> offers = npcQuests.values().stream()
                .filter(quest -> visibleQuestKeys.contains(quest.getId()))
                .map(quest -> {
                    String questKey = quest.getId();
                    QuestProgress tracker = progress.get(questKey);
                    Map<String, Integer> progressMap = QuestProgress.asMapOrEmpty(tracker);

                    return buildNpcView(
                            quest,
                            statuses.getOrDefault(questKey, QuestStatus.LOCKED),
                            progressMap,
                            context
                    );
                })
                .toList();

        menu.render(offers);
    }

    private QuestView buildNpcView(Quest quest, QuestStatus status, Map<String, Integer> progress, RequirementContext context) {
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

        return new QuestView(quest, status, progress, context, npcNames);
    }
}
