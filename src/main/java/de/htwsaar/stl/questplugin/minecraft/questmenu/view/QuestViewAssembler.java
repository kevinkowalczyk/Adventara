package de.htwsaar.stl.questplugin.minecraft.questmenu.view;

import de.htwsaar.stl.questplugin.npc.NpcDefinition;
import de.htwsaar.stl.questplugin.npc.NpcRepository;
import de.htwsaar.stl.questplugin.progress.model.QuestProgress;
import de.htwsaar.stl.questplugin.progress.service.QuestProgressService;
import de.htwsaar.stl.questplugin.quest.model.Objective;
import de.htwsaar.stl.questplugin.quest.model.ObjectiveType;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import de.htwsaar.stl.questplugin.quest.model.Requirement;
import de.htwsaar.stl.questplugin.quest.model.RequirementContext;
import de.htwsaar.stl.questplugin.quest.model.RequirementType;
import de.htwsaar.stl.questplugin.skills.domain.progression.SkillProgressionService;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Builds quest views for both the general quest menu and NPC menus. */
@Component
@RequiredArgsConstructor
public final class QuestViewAssembler {

    private final QuestProgressService progressService;
    private final SkillProgressionService skillService;
    private final NpcRepository npcRepository;

    public List<QuestView> assemble(
            UUID player,
            Collection<Quest> quests,
            Map<String, QuestStatus> statuses,
            Optional<String> activatedViaNpc
    ) {
        Set<String> completedQuests = statuses.entrySet().stream()
                .filter(entry -> entry.getValue() == QuestStatus.COMPLETED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());

        RequirementContext context = new RequirementContext(
                completedQuests,
                skillService.getSkills(player),
                activatedViaNpc
        );
        Map<String, QuestProgress> progress = progressService.getQuestProgress(player);
        Map<String, String> npcNames = new HashMap<>();

        return quests.stream()
                .map(quest -> new QuestView(
                        quest,
                        statuses.getOrDefault(quest.getId(), QuestStatus.LOCKED),
                        QuestProgress.asMapOrEmpty(progress.get(quest.getId())),
                        context,
                        npcDisplayNames(quest, npcNames)
                ))
                .toList();
    }

    private Map<String, String> npcDisplayNames(Quest quest, Map<String, String> resolvedNames) {
        Stream<String> requirements = quest.getRequirements().stream()
                .filter(requirement -> requirement.getType() == RequirementType.TALK_TO_NPC)
                .map(Requirement::getNpc);
        Stream<String> deliveries = quest.getObjectives().stream()
                .filter(objective -> objective.getType() == ObjectiveType.DELIVERY)
                .map(Objective::getNpc);

        return Stream.concat(requirements, deliveries)
                .filter(Objects::nonNull)
                .filter(id -> !id.isBlank())
                .distinct()
                .collect(Collectors.toUnmodifiableMap(
                        id -> id,
                        id -> resolvedNames.computeIfAbsent(id, this::resolveNpcName)
                ));
    }

    private String resolveNpcName(String npcId) {
        return npcRepository.find(npcId)
                .map(NpcDefinition::getDisplayName)
                .filter(name -> !name.isBlank())
                .orElse(npcId);
    }
}
