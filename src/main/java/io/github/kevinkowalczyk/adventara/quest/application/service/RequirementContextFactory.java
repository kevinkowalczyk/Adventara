package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.RequirementContextSource;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Builds requirement contexts from cached quest statuses and the other features' player state. */
final class RequirementContextFactory {

    private final QuestLogRepository logs;
    private final RequirementContextSource contextSource;

    RequirementContextFactory(QuestLogRepository logs, RequirementContextSource contextSource) {
        this.logs = logs;
        this.contextSource = contextSource;
    }

    /** Context for automatic unlocks outside an NPC interaction. */
    RequirementContext forPlayer(UUID player) {
        return contextSource.contextFor(player, completedQuests(player), Optional.empty());
    }

    /** Context for an interaction with the given NPC. */
    RequirementContext forNpcInteraction(UUID player, NpcId npcId) {
        return contextSource.contextFor(player, completedQuests(player), Optional.of(npcId));
    }

    private Set<QuestId> completedQuests(UUID player) {
        return logs.find(player)
                .map(log -> log.questsWithStatus(QuestStatus.COMPLETED))
                .orElseGet(Set::of);
    }
}
