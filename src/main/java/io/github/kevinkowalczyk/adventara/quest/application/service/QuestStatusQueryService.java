package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Answers status questions from the gameplay store without changing it. */
@Service
@RequiredArgsConstructor
public class QuestStatusQueryService implements QuestStatusQuery {

    private final QuestStatusStore store;

    @Override
    public Optional<QuestStatus> statusOf(UUID player, QuestId questId) {
        return store.get(player, questId);
    }

    @Override
    public PlayerQuestStatuses allFor(UUID player) {
        return store.getAll(player);
    }

    @Override
    public Set<QuestId> keysWithStatus(UUID player, QuestStatus status) {
        return store.getAll(player).statuses().entrySet().stream()
                .filter(entry -> entry.getValue() == status)
                .map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public boolean isActive(UUID player, QuestId questId) {
        return store.get(player, questId).filter(status -> status == QuestStatus.ACTIVE).isPresent();
    }
}
