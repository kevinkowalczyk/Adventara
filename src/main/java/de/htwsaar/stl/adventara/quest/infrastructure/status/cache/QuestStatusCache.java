package de.htwsaar.stl.adventara.quest.infrastructure.status.cache;

import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface QuestStatusCache {

    void put(UUID player, String questName, QuestStatus questStatus);

    void putAll(UUID player, Map<String, QuestStatus> questStatusMap);

    Optional<QuestStatus> get(UUID player, String questName);

    Map<String, QuestStatus> getAll(UUID player);

    Map<String, QuestStatus> remove(UUID player);

    Map<UUID, Map<String, QuestStatus>> getAllCached();

    void empty();

}