package de.htwsaar.stl.adventara.quest.infrastructure.progress.cache;

import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface QuestProgressCache {

    void put(UUID player, String questName, QuestProgress progress);

    void putAll(UUID player, Map<String, QuestProgress> progressByQuest);

    Optional<QuestProgress> get(UUID player, String questName);

    Map<String, QuestProgress> getAll(UUID player);

    Map<String, QuestProgress> remove(UUID player);

    Map<UUID, Map<String, QuestProgress>> getAllCached();

    void removeProgress(UUID player, String questName);

    void markDirty(UUID player);

}
