package io.github.kevinkowalczyk.adventara.delivery.application.port.outbound;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.delivery.domain.RemovalResult;
import java.util.UUID;

/**
 * Provides synchronous inventory access for delivery use cases without exposing platform items.
 * Callers must already be in the player's owning execution context; this port does not dispatch
 * work or retry inventory mutations.
 */
public interface PlayerItemGateway {

    /**
     * Counts matching items in the player's storage inventory.
     *
     * @param player identity of the player whose inventory is inspected
     * @param item platform-independent item key to match
     * @return matching quantity, or zero for an unavailable player or unsupported item
     */
    int count(UUID player, ItemKey item);

    /**
     * Removes exactly the requested quantity or leaves the inventory unchanged.
     * The caller records progress only after {@link RemovalResult#REMOVED}.
     *
     * @param player identity of the player delivering the items
     * @param item platform-independent item key to remove
     * @param amount required positive quantity
     * @return removal success, unavailable player, or insufficient items; unsupported items
     *         and nonpositive amounts are treated as insufficient items
     */
    RemovalResult remove(UUID player, ItemKey item, int amount);
}
