package de.htwsaar.stl.adventara.delivery.application.service;

import de.htwsaar.stl.adventara.delivery.application.port.PlayerItemGateway;
import de.htwsaar.stl.adventara.delivery.application.port.inbound.DeliveryReadinessQuery;
import de.htwsaar.stl.adventara.delivery.domain.ItemKey;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/** Counts delivery items through the inventory gateway. */
@Service
@RequiredArgsConstructor
public class DeliveryReadinessQueryService implements DeliveryReadinessQuery {

    private final PlayerItemGateway itemGateway;

    @Override
    public int carriedAmount(UUID playerId, String item) {
        try {
            return itemGateway.count(playerId, ItemKey.parse(item));
        } catch (IllegalArgumentException invalidItem) {
            return 0;
        }
    }
}
