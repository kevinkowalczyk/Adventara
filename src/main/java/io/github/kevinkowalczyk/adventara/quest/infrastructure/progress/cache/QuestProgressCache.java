package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestProgressStore;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Gameplay progress store plus the bulk operations used by load, save and unload. */
public interface QuestProgressCache extends QuestProgressStore {

    void putAll(UUID player, Map<QuestId, QuestProgress> progressByQuest);

    Map<QuestId, QuestProgress> remove(UUID player);

    Map<UUID, Map<QuestId, QuestProgress>> getAllCached();

    /** @return immutable quest keys whose persisted rows must be deleted by the next save */
    Set<QuestId> pendingRemovals(UUID player);

    /** Forgets removals that a successful save has deleted; newer removals stay pending. */
    void clearPendingRemovals(UUID player, Set<QuestId> deletedQuestIds);

}
