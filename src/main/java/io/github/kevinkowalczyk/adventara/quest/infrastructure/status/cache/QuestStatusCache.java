package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache;

import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Holds one live {@link QuestLog} per loaded player, plus the bulk operations used by load, save and unload. */
@Component
@RequiredArgsConstructor
public final class QuestStatusCache implements QuestLogRepository {

    private final Map<UUID, QuestLog> logs = new ConcurrentHashMap<>();

    private final PlayerDataCache playerDataCache;

    @Override
    public QuestLog of(UUID player) {
        return logs.computeIfAbsent(player, QuestLog::empty);
    }

    @Override
    public Optional<QuestLog> find(UUID player) {
        return Optional.ofNullable(logs.get(player));
    }

    @Override
    public void changed(QuestLog log) {
        playerDataCache.markDirty(log.player());
    }

    /** Replaces the cached statuses of the snapshot's player with the restored snapshot. */
    public void putAll(PlayerQuestStatuses snapshot) {
        logs.put(snapshot.player(), QuestLog.restore(snapshot));
    }

    /** @return an immutable snapshot of all cached statuses of the player, empty if none are cached */
    public PlayerQuestStatuses getAll(UUID player) {
        return find(player)
                .map(QuestLog::snapshot)
                .orElseGet(() -> PlayerQuestStatuses.empty(player));
    }

    public PlayerQuestStatuses remove(UUID player) {
        QuestLog removed = logs.remove(player);
        return removed == null ? PlayerQuestStatuses.empty(player) : removed.snapshot();
    }

    public List<PlayerQuestStatuses> getAllCached() {
        return List.copyOf(logs.values().stream()
                .map(QuestLog::snapshot)
                .toList());
    }

    public void empty() {
        logs.clear();
    }
}
