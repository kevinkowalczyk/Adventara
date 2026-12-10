package io.github.kevinkowalczyk.adventara.quest.application.port.inbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Reads the cached quest statuses of a player. Synchronous, read-only and safe from any thread.
 * While player data is still loading the result may be incomplete.
 */
public interface QuestStatusQuery {

    /** @return the status, or empty for unknown quests or players that are not loaded */
    Optional<QuestStatus> statusOf(UUID player, QuestId questId);

    /** @return immutable snapshot of all statuses of the player, empty if none are cached */
    PlayerQuestStatuses allFor(UUID player);

    /** @return immutable keys of all quests currently in the given status */
    Set<QuestId> keysWithStatus(UUID player, QuestStatus status);

    /** @return whether the quest is currently {@link QuestStatus#ACTIVE} */
    boolean isActive(UUID player, QuestId questId);
}
