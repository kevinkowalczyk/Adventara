package de.htwsaar.stl.questplugin.cache;

import de.htwsaar.stl.questplugin.quests.progress.QuestProgress;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class QuestProgressCacheImpl implements QuestProgressCache {

    private final Map<UUID, Map<String, QuestProgress>> cache = new ConcurrentHashMap<>();

    @Override
    public void put(UUID player, String questName, QuestProgress progress) {
        cache.computeIfAbsent(player, p -> new ConcurrentHashMap<>())
                .put(questName, progress);
    }

    @Override
    public void putAll(UUID player, Map<String, QuestProgress> progressByQuest) {
        cache.put(player, new ConcurrentHashMap<>(progressByQuest));
    }

    @Override
    public Optional<QuestProgress> get(UUID player, String questName) {
        return Optional.of(cache.get(player).get(questName));
    }

    @Override
    public Map<String, QuestProgress> getAll(UUID player) {
        return cache.get(player);
    }

    @Override
    public Map<String, QuestProgress> remove(UUID player) {
        return cache.remove(player);
    }

    @Override
    public Map<UUID, Map<String, QuestProgress>> getAllCached() {
        return Map.copyOf(cache);
    }
}
