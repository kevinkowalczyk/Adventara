package de.htwsaar.stl.adventara.quest.bukkit.menu.view;

import de.htwsaar.stl.adventara.npc.application.port.inbound.NpcCatalogQuery;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.model.objective.DeliveryObjective;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.RequirementContext;
import de.htwsaar.stl.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import de.htwsaar.stl.adventara.quest.application.port.inbound.QuestProgressQuery;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.skills.application.port.inbound.SkillSnapshotQuery;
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

    private final QuestProgressQuery progressQuery;
    private final SkillSnapshotQuery skills;
    private final NpcCatalogQuery npcCatalog;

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
                skills.snapshotsOf(player),
                activatedViaNpc
        );
        Map<String, Map<String, Integer>> progress = progressQuery.allProgressOf(player);
        Map<String, String> npcNames = new HashMap<>();

        return quests.stream()
                .map(quest -> new QuestView(
                        quest,
                        statuses.getOrDefault(quest.id(), QuestStatus.LOCKED),
                        progress.getOrDefault(quest.id(), Map.of()),
                        context,
                        npcDisplayNames(quest, npcNames)
                ))
                .toList();
    }

    private Map<String, String> npcDisplayNames(Quest quest, Map<String, String> resolvedNames) {
        Stream<String> requirements = quest.requirements().stream()
                .filter(TalkToNpcRequirement.class::isInstance)
                .map(TalkToNpcRequirement.class::cast)
                .map(TalkToNpcRequirement::npc);
        Stream<String> deliveries = quest.objectives().stream()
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
        return npcCatalog.displayNameOf(npcId);
    }
}
