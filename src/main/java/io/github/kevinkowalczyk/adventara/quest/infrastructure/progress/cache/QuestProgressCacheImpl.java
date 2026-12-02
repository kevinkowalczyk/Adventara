package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class QuestProgressCacheImpl implements QuestProgressCache {

    private final Map<UUID, Map<String, QuestProgress>> cache = new ConcurrentHashMap<>();
    private final Map<UUID, Set<String>> pendingRemovals = new ConcurrentHashMap<>();

    private final PlayerDataCache playerDataCache;

    @Override
    public void put(UUID player, String questName, QuestProgress progress) {
        cache.computeIfAbsent(player, p -> new ConcurrentHashMap<>())
                .put(questName, progress);

        playerDataCache.markDirty(player);
    }

    @Override
    public void putAll(UUID player, Map<String, QuestProgress> progressByQuest) {
        cache.put(player, new ConcurrentHashMap<>(progressByQuest));
    }

    @Override
    public Optional<QuestProgress> get(UUID player, String questName) {

        Map<String, QuestProgress> progresses = cache.get(player);
        return progresses == null ? Optional.empty() : Optional.ofNullable(progresses.get(questName));
    }

    @Override
    public Map<String, QuestProgress> getAll(UUID player) {

        Map<String, QuestProgress> progresses = cache.get(player);
        return progresses == null ? Map.of() : Map.copyOf(progresses);
    }

    @Override
    public Map<String, QuestProgress> remove(UUID player) {
        pendingRemovals.remove(player);
        Map<String, QuestProgress> removed = cache.remove(player);
        return removed == null ? Map.of() : Map.copyOf(removed);
    }

    @Override
    public Map<UUID, Map<String, QuestProgress>> getAllCached() {
        Map<UUID, Map<String, QuestProgress>> snapshot = new HashMap<>();
        cache.forEach((player, progresses) -> snapshot.put(player, Map.copyOf(progresses)));
        return Map.copyOf(snapshot);
    }

    @Override
    public void removeProgress(UUID player, String questName) {
        cache.computeIfPresent(player, (ignored, progresses) -> {
            progresses.remove(questName);
            return progresses;
        });
        pendingRemovals.computeIfAbsent(player, ignored -> ConcurrentHashMap.newKeySet()).add(questName);
        playerDataCache.markDirty(player);
    }

    @Override
    public Set<String> pendingRemovals(UUID player) {
        return Set.copyOf(pendingRemovals.getOrDefault(player, Set.of()));
    }

    @Override
    public void clearPendingRemovals(UUID player, Set<String> deletedQuestKeys) {
        pendingRemovals.computeIfPresent(player, (ignored, pending) -> {
            pending.removeAll(deletedQuestKeys);
            return pending.isEmpty() ? null : pending;
        });
    }

    @Override
    public void markDirty(UUID player) {
        playerDataCache.markDirty(player);
    }
}
