package io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound;

import io.github.kevinkowalczyk.adventara.quest.domain.model.Reward;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardGrantReport;
import java.util.List;
import java.util.UUID;

/** Coordinates an ordered, single-attempt grant without owning inventory or economy state. */
public interface RewardGrantUseCase {

    /**
     * Grants requests in their original order, retaining duplicates and each attempt's outcome.
     * The caller must execute in the recipient's owning context; this synchronous method does
     * not schedule, retry, roll back earlier grants, or change quest completion state. Repeating a
     * grant that had no effect is up to {@link RewardClaimUseCase}.
     * Skill XP uses the existing progression service and QUEST_REWARD source. Missing economy
     * retains the gold-nugget fallback and explicitly reports both outcomes. Item rewards are built
     * from their {@code rewards.yml} definition; an id without definition fails that entry only.
     *
     * @param playerId non-null UUID of the recipient
     * @param rewards non-null ordered list of quest rewards, with no null elements
     * @return immutable primary/fallback outcomes and an aggregate status; empty lists succeed
     */
    RewardGrantReport grantRewards(UUID playerId, List<Reward> rewards);
}
