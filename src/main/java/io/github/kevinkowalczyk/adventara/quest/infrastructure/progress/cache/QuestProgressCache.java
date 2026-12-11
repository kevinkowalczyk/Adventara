package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestProgressStore;
import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gameplay progress store plus the bulk operations used by load, save and unload. */
@Component
@RequiredArgsConstructor
public final class QuestProgressCache implements QuestProgressStore {

    private final Map<UUID, Map<QuestId, QuestProgress>> cache = new ConcurrentHashMap<>();
    private final Map<UUID, Set<QuestId>> pendingRemovals = new ConcurrentHashMap<>();

    private final PlayerDataCache playerDataCache;

    @Override
    public void put(UUID player, QuestId questName, QuestProgress progress) {
        cache.computeIfAbsent(player, p -> new ConcurrentHashMap<>())
                .put(questName, progress);

        playerDataCache.markDirty(player);
    }

    public void putAll(PlayerQuestProgress snapshot) {
        cache.put(snapshot.player(), new ConcurrentHashMap<>(snapshot.quests()));
    }

    @Override
    public Optional<QuestProgress> get(UUID player, QuestId questName) {

        Map<QuestId, QuestProgress> progresses = cache.get(player);
        return progresses == null ? Optional.empty() : Optional.ofNullable(progresses.get(questName));
    }

    @Override
    public PlayerQuestProgress getAll(UUID player) {
        return snapshotOf(player, cache.get(player));
    }

    public PlayerQuestProgress remove(UUID player) {
        pendingRemovals.remove(player);
        return snapshotOf(player, cache.remove(player));
    }

    public List<PlayerQuestProgress> getAllCached() {
        return List.copyOf(cache.entrySet().stream()
                .map(entry -> snapshotOf(entry.getKey(), entry.getValue()))
                .toList());
    }

    private static PlayerQuestProgress snapshotOf(UUID player, Map<QuestId, QuestProgress> progresses) {
        return progresses == null
                ? PlayerQuestProgress.empty(player)
                : new PlayerQuestProgress(player, progresses);
    }

    @Override
    public void removeProgress(UUID player, QuestId questName) {
        cache.computeIfPresent(player, (ignored, progresses) -> {
            progresses.remove(questName);
            return progresses;
        });
        pendingRemovals.computeIfAbsent(player, ignored -> ConcurrentHashMap.newKeySet()).add(questName);
        playerDataCache.markDirty(player);
    }

    /** @return immutable quest keys whose persisted rows must be deleted by the next save */
    public Set<QuestId> pendingRemovals(UUID player) {
        return Set.copyOf(pendingRemovals.getOrDefault(player, Set.of()));
    }

    /** Forgets removals that a successful save has deleted; newer removals stay pending. */
    public void clearPendingRemovals(UUID player, Set<QuestId> deletedQuestIds) {
        pendingRemovals.computeIfPresent(player, (ignored, pending) -> {
            pending.removeAll(deletedQuestIds);
            return pending.isEmpty() ? null : pending;
        });
    }

    @Override
    public void markDirty(UUID player) {
        playerDataCache.markDirty(player);
    }
}
