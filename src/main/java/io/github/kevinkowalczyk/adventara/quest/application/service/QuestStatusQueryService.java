package io.github.kevinkowalczyk.adventara.quest.application.service;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Answers status questions from the cached quest logs without changing them. */
@Service
@RequiredArgsConstructor
public class QuestStatusQueryService implements QuestStatusQuery {

    private final QuestLogRepository logs;

    @Override
    public Optional<QuestStatus> statusOf(UUID player, QuestId questId) {
        return logs.find(player).flatMap(log -> log.statusOf(questId));
    }

    @Override
    public PlayerQuestStatuses allFor(UUID player) {
        return logs.find(player)
                .map(QuestLog::snapshot)
                .orElseGet(() -> PlayerQuestStatuses.empty(player));
    }

    @Override
    public Set<QuestId> keysWithStatus(UUID player, QuestStatus status) {
        return logs.find(player)
                .map(log -> log.questsWithStatus(status))
                .orElseGet(Set::of);
    }

    @Override
    public boolean isActive(UUID player, QuestId questId) {
        return statusOf(player, questId).filter(status -> status == QuestStatus.ACTIVE).isPresent();
    }
}
