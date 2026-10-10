package de.htwsaar.stl.adventara.quest.bukkit.menu.view;

import de.htwsaar.stl.adventara.npc.domain.model.NpcDefinition;
import de.htwsaar.stl.adventara.npc.domain.repository.NpcRepository;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.RequirementContext;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import de.htwsaar.stl.adventara.quest.domain.progress.service.QuestProgressService;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.progression.SkillProgressionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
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
                skillService.getSkills(player).stream()
                        .map(Skill::snapshot)
                        .toList(),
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
                .filter(TalkToNpcRequirement.class::isInstance)
                .map(TalkToNpcRequirement.class::cast)
                .map(TalkToNpcRequirement::npc);
        Stream<String> deliveries = quest.getObjectives().stream()
                .filter(DeliveryObjective.class::isInstance)
                .map(DeliveryObjective.class::cast)
                .map(DeliveryObjective::npc);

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
