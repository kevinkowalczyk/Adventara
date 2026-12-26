package io.github.kevinkowalczyk.adventara.quest.domain.log;

import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One reward of a completed quest that the player has not verifiably received.
 *
 * <p>The claim keeps the reward as it was when the quest was completed, so later changes to the quest
 * definition do not affect it. It has its own id, because an administrator can reset a quest and the
 * player can then complete it again.</p>
 *
 * @param id identifies this claim
 * @param questId the completed quest
 * @param reward the reward and amount at completion
 * @param state where the delivery stands
 * @param createdAt when the quest was completed
 */
public record RewardClaim(UUID id, QuestId questId, Reward reward, RewardClaimState state, Instant createdAt) {

    public RewardClaim {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(questId, "questId");
        Objects.requireNonNull(reward, "reward");
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    /** @return a new open claim for one reward of the quest */
    static RewardClaim open(Quest quest, Reward reward, Instant createdAt) {
        return new RewardClaim(UUID.randomUUID(), quest.id(), reward, RewardClaimState.OPEN, createdAt);
    }

    RewardClaim withState(RewardClaimState newState) {
        return new RewardClaim(id, questId, reward, newState, createdAt);
    }
}
