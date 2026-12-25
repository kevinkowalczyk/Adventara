package io.github.kevinkowalczyk.adventara.quest.domain.log;

import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import java.util.List;
import java.util.Objects;

/**
 * Statuses, progress and reward claims of one player taken from one {@link QuestLog} in one call, so they
 * always describe the same moment. The progress holds copies, never the live trackers.
 */
public record QuestLogSnapshot(
        PlayerQuestStatuses statuses,
        PlayerQuestProgress progress,
        List<RewardClaim> rewardClaims
) {

    public QuestLogSnapshot {
        Objects.requireNonNull(statuses, "statuses");
        Objects.requireNonNull(progress, "progress");
        rewardClaims = List.copyOf(rewardClaims);
        if (!statuses.player().equals(progress.player())) {
            throw new IllegalArgumentException("statuses and progress belong to different players");
        }
    }
}
