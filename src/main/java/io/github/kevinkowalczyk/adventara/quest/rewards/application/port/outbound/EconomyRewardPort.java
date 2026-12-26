package io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound;

import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import java.util.UUID;

/** Money bookings performed synchronously in the recipient's owning execution context. */
public interface EconomyRewardPort {

    /**
     * Attempts exactly one deposit without retrying or substituting item rewards.
     * The caller supplies scheduler ownership; the adapter must not defer execution.
     * A failure may follow provider side effects and does not promise rollback.
     *
     * @param playerId non-null UUID of the connected recipient whose context the caller owns
     * @param amount positive configured currency amount
     * @return SUCCESS for a confirmed booking, PLAYER_UNAVAILABLE for a disconnected player,
     *         ECONOMY_UNAVAILABLE if no provider exists, REJECTED for a refused booking or incorrect
     *         context, or UNCERTAIN when the provider throws or gives no answer
     */
    RewardDeliveryResult deposit(UUID playerId, int amount);
}
