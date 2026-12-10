package io.github.kevinkowalczyk.adventara.quest.application.port.inbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import java.util.UUID;

/**
 * Administrative override of a quest status. It bypasses the lifecycle rules: no progress tracker
 * is created or removed and no lifecycle events besides the status update are published.
 */
public interface QuestStatusAdministration {

    /**
     * Sets the cached status of a known quest.
     *
     * @param player affected player
     * @param questId stable quest key
     * @param status status to force
     * @return {@code false} if the quest is unknown and nothing was changed
     */
    boolean forceStatus(UUID player, QuestId questId, QuestStatus status);
}
