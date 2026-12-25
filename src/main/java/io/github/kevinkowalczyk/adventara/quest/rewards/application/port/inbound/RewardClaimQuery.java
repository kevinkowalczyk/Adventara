package io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import java.util.UUID;

/** Reads which rewards of completed quests are still outstanding. */
public interface RewardClaimQuery {

    /**
     * Reads cached data; synchronous and safe from any thread.
     *
     * @return whether a reward of the quest is not verifiably delivered, i.e. open or uncertain
     */
    boolean hasUndeliveredRewards(UUID player, QuestId questId);
}
