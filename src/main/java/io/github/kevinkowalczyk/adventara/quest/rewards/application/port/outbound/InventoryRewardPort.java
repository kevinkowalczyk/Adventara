package io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound;

import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryResult;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import java.util.UUID;

/** Inventory operations performed synchronously in the receiving player's owning context. */
public interface InventoryRewardPort {

    /**
     * Checks that the player is available and this call owns their execution context.
     * No inventory or world mutation occurs. The caller dispatches the entire grant;
     * implementations must not defer operations to a different scheduler.
     *
     * @param playerId non-null UUID of the reward recipient
     * @return SUCCESS when delivery may proceed, PLAYER_UNAVAILABLE when disconnected,
     *         or REJECTED when the context is unsuitable
     */
    RewardDeliveryResult checkPlayer(UUID playerId);

    /**
     * Creates and grants items once, split into full stacks, dropping inventory overflow at the
     * player's location. Failed attempts may have applied
     * partial side effects; this contract promises neither rollback nor safe repetition.
     *
     * @param playerId non-null UUID of the recipient whose context the caller owns
     * @param item non-null item definition, including the gold-nugget money fallback
     * @param amount positive configured item quantity
     * @return SUCCESS after insertion and all overflow drops, PLAYER_UNAVAILABLE if absent,
     *         REJECTED for unsupported items or incorrect context,
     *         or UNCERTAIN for errors that may follow a partial delivery
     */
    RewardDeliveryResult grantItems(UUID playerId, RewardItem item, int amount);
}
