package io.github.kevinkowalczyk.adventara.testsupport;

import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Map-backed quest log repository for application tests that do not need the player-data cache.
 * {@link #get}, {@link #getAll} and {@link #put} are test helpers: {@code put} overrides the status
 * and discards the recorded event, as a test setup should.
 */
public final class InMemoryQuestLogRepository implements QuestLogRepository {

    private final Map<UUID, QuestLog> logs = new HashMap<>();

    @Override
    public QuestLog of(UUID player) {
        return logs.computeIfAbsent(player, QuestLog::empty);
    }

    @Override
    public Optional<QuestLog> find(UUID player) {
        return Optional.ofNullable(logs.get(player));
    }

    @Override
    public List<QuestLog> loaded() {
        return List.copyOf(logs.values());
    }

    @Override
    public void changed(QuestLog log) {
        // In memory: nothing to persist.
    }

    /** Replaces the log of its player, for tests that need a log with progress already in it. */
    public void store(QuestLog log) {
        logs.put(log.player(), log);
    }

    public Optional<QuestStatus> get(UUID player, QuestId questId) {
        return find(player).flatMap(log -> log.statusOf(questId));
    }

    public PlayerQuestStatuses getAll(UUID player) {
        return find(player).map(QuestLog::snapshot).orElseGet(() -> PlayerQuestStatuses.empty(player));
    }

    public void put(UUID player, QuestId questId, QuestStatus status) {
        QuestLog log = of(player);
        log.overrideStatus(Quest.builder().id(questId).build(), status);
        log.pullEvents();
    }
}
