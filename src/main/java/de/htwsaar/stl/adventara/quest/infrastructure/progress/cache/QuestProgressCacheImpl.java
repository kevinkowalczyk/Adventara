package de.htwsaar.stl.adventara.quest.infrastructure.progress.cache;

import de.htwsaar.stl.adventara.playerdata.cache.PlayerDataCache;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
@RequiredArgsConstructor
public class QuestProgressCacheImpl implements QuestProgressCache {

    private final Map<UUID, Map<String, QuestProgress>> cache = new ConcurrentHashMap<>();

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

        if (!cache.containsKey(player)) {
            return Optional.empty();
        }

        return Optional.ofNullable(cache.get(player).get(questName));
    }

    @Override
    public Map<String, QuestProgress> getAll(UUID player) {

        if (!cache.containsKey(player)) {
            return Collections.emptyMap();
        }
        return Map.copyOf(cache.get(player));
    }

    @Override
    public Map<String, QuestProgress> remove(UUID player) {
        return cache.remove(player);
    }

    @Override
    public Map<UUID, Map<String, QuestProgress>> getAllCached() {
        return Map.copyOf(cache);
    }

    @Override
    public void removeProgress(UUID player, String questName) {
        Map<String, QuestProgress> progresses = cache.get(player);
        if (progresses != null) {
            progresses.remove(questName);
        }
    }

    @Override
    public void markDirty(UUID player) {
        playerDataCache.markDirty(player);
    }
}
