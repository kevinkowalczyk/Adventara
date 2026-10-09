package de.htwsaar.stl.adventara.quest.rewards.application.port;

import de.htwsaar.stl.adventara.quest.domain.enums.RewardType;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardDeliveryResult;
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
     *         or FAILED when the context is unsuitable
     */
    RewardDeliveryResult checkPlayer(UUID playerId);

    /**
     * Creates and grants items once, dropping inventory overflow at the player's location.
     * MONEY means the historical gold-nugget fallback. Failed attempts may have applied
     * partial side effects; this contract promises neither rollback nor safe repetition.
     *
     * @param playerId non-null UUID of the recipient whose context the caller owns
     * @param type non-null item reward identity, including MONEY for fallback
     * @param amount positive configured item quantity
     * @return SUCCESS after insertion and all overflow drops, PLAYER_UNAVAILABLE if absent,
     *         or FAILED for unsupported items, incorrect context or delivery errors
     */
    RewardDeliveryResult grantItems(UUID playerId, RewardType type, int amount);
}
