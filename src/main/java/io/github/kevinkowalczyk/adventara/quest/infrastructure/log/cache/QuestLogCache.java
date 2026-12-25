package io.github.kevinkowalczyk.adventara.quest.infrastructure.log.cache;

import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestLogRepository;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLogSnapshot;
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
public final class QuestLogCache implements QuestLogRepository {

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
    public List<QuestLog> loaded() {
        return List.copyOf(logs.values());
    }

    @Override
    public void changed(QuestLog log) {
        playerDataCache.markDirty(log.player());
    }

    /** Replaces the cached log of the restored log's player. */
    public void put(QuestLog restored) {
        logs.put(restored.player(), restored);
    }

    /** @return statuses and progress of the cached player taken together, empty when none are cached */
    public Optional<QuestLogSnapshot> snapshotOf(UUID player) {
        return find(player).map(QuestLog::persistenceSnapshot);
    }

    public void remove(UUID player) {
        logs.remove(player);
    }

    public List<QuestLogSnapshot> getAllCached() {
        return logs.values().stream()
                .map(QuestLog::persistenceSnapshot)
                .toList();
    }

    public void empty() {
        logs.clear();
    }
}
