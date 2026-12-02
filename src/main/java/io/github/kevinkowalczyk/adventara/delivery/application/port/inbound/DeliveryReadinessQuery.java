package io.github.kevinkowalczyk.adventara.delivery.application.port.inbound;

import java.util.UUID;

/**
 * Tells menus how much of a delivery item a player carries, so they can show "You carry 8 / 12"
 * and offer a delivery only when it can succeed. Reads the live inventory and must be called in
 * the player's owning context; never changes anything.
 */
public interface DeliveryReadinessQuery {

    /**
     * @param playerId player whose storage inventory is inspected
     * @param item configured delivery item without namespace, e.g. {@code oak_log}
     * @return matching quantity, or zero for an unavailable player or an unknown or invalid item
     */
    int carriedAmount(UUID playerId, String item);
}
