package io.github.kevinkowalczyk.adventara.quest.application.port.inbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.UUID;

/** Marks an active quest whose objectives are all complete as ready to hand in. */
public interface QuestReadinessUseCase {

    /**
     * Moves an active quest to {@code READY} and drops its progress tracker; persisted progress is
     * deleted by the next player save. Quests in other statuses are ignored.
     */
    void markReady(UUID player, QuestId questId);
}
