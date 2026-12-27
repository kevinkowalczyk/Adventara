package io.github.kevinkowalczyk.adventara.questui.bukkit.menu.view;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.npc.application.port.inbound.NpcCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.BlockTagObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.CraftItemObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.DeliveryObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EncounterObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.EntityKillObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.StructureObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.TalkToNpcObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.VisitLocationObjective;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.TalkToNpcRequirement;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestProgressQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.skills.application.port.inbound.SkillSnapshotQuery;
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
            Map<QuestId, QuestStatus> statuses,
            Optional<NpcId> activatedViaNpc
    ) {
        Set<QuestId> completedQuests = statuses.entrySet().stream()
                .filter(entry -> entry.getValue() == QuestStatus.COMPLETED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());

        RequirementContext context = new RequirementContext(
                completedQuests,
                skills.snapshotsOf(player),
                activatedViaNpc
        );
        PlayerQuestProgress progress = progressQuery.allProgressOf(player);
        Map<NpcId, String> npcNames = new HashMap<>();

        return quests.stream()
                .map(quest -> new QuestView(
                        quest,
                        statuses.getOrDefault(quest.id(), QuestStatus.LOCKED),
                        progress.amountsOf(quest.id()),
                        context,
                        npcDisplayNames(quest, npcNames)
                ))
                .toList();
    }

    private Map<NpcId, String> npcDisplayNames(Quest quest, Map<NpcId, String> resolvedNames) {
        Stream<NpcId> requirements = quest.requirements().stream()
                .filter(TalkToNpcRequirement.class::isInstance)
                .map(TalkToNpcRequirement.class::cast)
                .map(TalkToNpcRequirement::npcId);
        Stream<NpcId> objectives = quest.objectives().stream()
                .flatMap(objective -> switch (objective) {
                    case DeliveryObjective delivery -> Stream.of(delivery.npcId());
                    case TalkToNpcObjective talk -> Stream.of(talk.npcId());
                    case BlockObjective ignored -> Stream.empty();
                    case BlockTagObjective ignored -> Stream.empty();
                    case EntityKillObjective ignored -> Stream.empty();
                    case EncounterObjective ignored -> Stream.empty();
                    case StructureObjective ignored -> Stream.empty();
                    case VisitLocationObjective ignored -> Stream.empty();
                    case CraftItemObjective ignored -> Stream.empty();
                });

        return Stream.concat(requirements, objectives)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toUnmodifiableMap(
                        id -> id,
                        id -> resolvedNames.computeIfAbsent(id, this::resolveNpcName)
                ));
    }

    private String resolveNpcName(NpcId npcId) {
        return npcCatalog.displayNameOf(npcId);
    }
}
