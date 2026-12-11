package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.HashMap;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gameplay status store plus the bulk operations used by load, save and unload. */
@Component
@RequiredArgsConstructor
public final class QuestStatusCache implements QuestStatusStore {

    private final Map<UUID, Map<QuestId, QuestStatus>> questStatusCache = new ConcurrentHashMap<>();

    private final PlayerDataCache playerDataCache;

    @Override
    public void put(final UUID player, final QuestId questName, final QuestStatus questStatus) {
        questStatusCache.computeIfAbsent(player, p -> new ConcurrentHashMap<>())
                .put(questName, questStatus);


        playerDataCache.markDirty(player);
    }

    public void putAll(UUID player, Map<QuestId, QuestStatus> questStatusMap) {
        questStatusCache.put(player, new ConcurrentHashMap<>(questStatusMap));
    }

    @Override
    public Optional<QuestStatus> get(UUID player, QuestId questName) {
        Map<QuestId, QuestStatus> statuses = questStatusCache.get(player);

        if (statuses == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(statuses.get(questName));
    }

    @Override
    public Map<QuestId, QuestStatus> getAll(UUID player) {
        return Map.copyOf(questStatusCache.getOrDefault(player, Map.of()));
    }

    public Map<QuestId, QuestStatus> remove(UUID player) {
        Map<QuestId, QuestStatus> removed = questStatusCache.remove(player);

        if (removed == null) {
            return Map.of();
        }

        return Map.copyOf(removed);
    }

    public Map<UUID, Map<QuestId, QuestStatus>> getAllCached() {
        Map<UUID, Map<QuestId, QuestStatus>> result = new HashMap<>();

        questStatusCache.forEach((player, statuses) ->
                result.put(player, Map.copyOf(statuses))
        );

        return Map.copyOf(result);
    }

    public void empty() {
        questStatusCache.clear();
    }
}
