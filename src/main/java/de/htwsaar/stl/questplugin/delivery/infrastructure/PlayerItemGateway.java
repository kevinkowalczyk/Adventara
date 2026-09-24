package de.htwsaar.stl.questplugin.delivery.infrastructure;

import de.htwsaar.stl.questplugin.delivery.domain.ItemKey;
import de.htwsaar.stl.questplugin.delivery.domain.RemovalResult;

import java.util.UUID;

public interface PlayerItemGateway {

    /** Counts matching items in the player's storage inventory. */
    int count(UUID player, ItemKey item);

    /**
     * Removes exactly {@code amount} items or leaves the inventory unchanged.
     * The caller records progress only after {@link RemovalResult#REMOVED}.
     */
    RemovalResult remove(
            UUID player,
            ItemKey item,
            int amount
    );

}
