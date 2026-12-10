package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;

import java.util.Map;
import java.util.UUID;

/** Gameplay status store plus the bulk operations used by load, save and unload. */
public interface QuestStatusCache extends QuestStatusStore {

    void putAll(UUID player, Map<QuestId, QuestStatus> questStatusMap);

    Map<QuestId, QuestStatus> remove(UUID player);

    Map<UUID, Map<QuestId, QuestStatus>> getAllCached();

    void empty();

}
