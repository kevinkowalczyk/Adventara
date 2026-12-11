package io.github.kevinkowalczyk.adventara.quest.domain.log;

import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import java.util.Objects;

/**
 * Statuses and progress of one player taken from one {@link QuestLog} in one call, so the two
 * always describe the same moment. The progress holds copies, never the live trackers.
 */
public record QuestLogSnapshot(PlayerQuestStatuses statuses, PlayerQuestProgress progress) {

    public QuestLogSnapshot {
        Objects.requireNonNull(statuses, "statuses");
        Objects.requireNonNull(progress, "progress");
        if (!statuses.player().equals(progress.player())) {
            throw new IllegalArgumentException("statuses and progress belong to different players");
        }
    }
}
