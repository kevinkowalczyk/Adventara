package io.github.kevinkowalczyk.adventara.delivery.application.service;

import io.github.kevinkowalczyk.adventara.delivery.application.port.outbound.PlayerItemGateway;
import io.github.kevinkowalczyk.adventara.delivery.application.port.inbound.DeliveryReadinessQuery;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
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
