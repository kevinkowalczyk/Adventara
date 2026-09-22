package de.htwsaar.stl.questplugin.delivery.infrastructure;

import de.htwsaar.stl.questplugin.delivery.domain.ItemKey;
import de.htwsaar.stl.questplugin.delivery.domain.RemovalResult;

import java.util.UUID;

public interface PlayerItemGateway {

    int count(UUID player, ItemKey item);

    RemovalResult remove(
            UUID player,
            ItemKey item,
            int amount
    );

}
