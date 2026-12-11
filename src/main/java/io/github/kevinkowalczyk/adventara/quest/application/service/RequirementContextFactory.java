package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.RequirementContextSource;
import io.github.kevinkowalczyk.adventara.quest.domain.model.requirement.RequirementContext;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Builds requirement contexts from cached quest statuses and the other features' player state. */
final class RequirementContextFactory {

    private final QuestStatusStore statusStore;
    private final RequirementContextSource contextSource;

    RequirementContextFactory(QuestStatusStore statusStore, RequirementContextSource contextSource) {
        this.statusStore = statusStore;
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
        return statusStore.getAll(player).statuses().entrySet().stream()
                .filter(entry -> entry.getValue() == QuestStatus.COMPLETED)
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }
}
