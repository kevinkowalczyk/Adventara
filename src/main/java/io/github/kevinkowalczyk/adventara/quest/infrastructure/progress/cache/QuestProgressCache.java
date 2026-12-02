package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache;

import io.github.kevinkowalczyk.adventara.quest.application.port.QuestProgressStore;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Gameplay progress store plus the bulk operations used by load, save and unload. */
public interface QuestProgressCache extends QuestProgressStore {

    void putAll(UUID player, Map<String, QuestProgress> progressByQuest);

    Map<String, QuestProgress> remove(UUID player);

    Map<UUID, Map<String, QuestProgress>> getAllCached();

    /** @return immutable quest keys whose persisted rows must be deleted by the next save */
    Set<String> pendingRemovals(UUID player);

    /** Forgets removals that a successful save has deleted; newer removals stay pending. */
    void clearPendingRemovals(UUID player, Set<String> deletedQuestKeys);

}
