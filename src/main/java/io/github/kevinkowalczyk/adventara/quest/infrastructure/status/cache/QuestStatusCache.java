package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache;

import io.github.kevinkowalczyk.adventara.quest.application.port.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;

import java.util.Map;
import java.util.UUID;

/** Gameplay status store plus the bulk operations used by load, save and unload. */
public interface QuestStatusCache extends QuestStatusStore {

    void putAll(UUID player, Map<String, QuestStatus> questStatusMap);

    Map<String, QuestStatus> remove(UUID player);

    Map<UUID, Map<String, QuestStatus>> getAllCached();

    void empty();

}
