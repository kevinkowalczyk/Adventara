package io.github.kevinkowalczyk.adventara.quest.application.port.outbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Optional;
import java.util.UUID;

/**
 * Holds the gameplay-time quest statuses of loaded players. Calls are synchronous, in-memory and
 * safe from any thread; writes mark the player dirty so the next save persists them.
 */
public interface QuestStatusStore {

    /** @return the cached status, or empty for unknown quests or players that are not loaded */
    Optional<QuestStatus> get(UUID player, QuestId questId);

    /** @return an immutable snapshot of all cached statuses of the player, empty if none are cached */
    PlayerQuestStatuses getAll(UUID player);

    /** Replaces one cached status and marks the player dirty. */
    void put(UUID player, QuestId questId, QuestStatus status);
}
