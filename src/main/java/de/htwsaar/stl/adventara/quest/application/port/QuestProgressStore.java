package de.htwsaar.stl.adventara.quest.application.port;

import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Holds the live progress trackers of loaded players. Calls are synchronous, in-memory and safe
 * from any thread; the trackers themselves synchronise their own mutations.
 */
public interface QuestProgressStore {

    /** @return the live tracker of one quest, or empty when the quest is not tracked */
    Optional<QuestProgress> get(UUID player, String questKey);

    /** @return immutable snapshot of the player's live trackers indexed by quest key */
    Map<String, QuestProgress> getAll(UUID player);

    /** Stores a tracker and marks the player dirty. */
    void put(UUID player, String questKey, QuestProgress progress);

    /** Removes one tracker from memory only. */
    void removeProgress(UUID player, String questKey);

    /** Marks the player dirty after a tracker was mutated in place. */
    void markDirty(UUID player);
}
