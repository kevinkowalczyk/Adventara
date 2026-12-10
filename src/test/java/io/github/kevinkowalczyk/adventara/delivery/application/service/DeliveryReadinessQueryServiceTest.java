package io.github.kevinkowalczyk.adventara.delivery.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.delivery.application.port.outbound.PlayerItemGateway;
import io.github.kevinkowalczyk.adventara.delivery.domain.ItemKey;
import io.github.kevinkowalczyk.adventara.delivery.domain.RemovalResult;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DeliveryReadinessQueryServiceTest {

    private final UUID player = UUID.randomUUID();
    private final Map<ItemKey, Integer> inventory = new HashMap<>();
    private final PlayerItemGateway gateway = new PlayerItemGateway() {
        @Override
        public int count(UUID playerId, ItemKey item) {
            return playerId.equals(player) ? inventory.getOrDefault(item, 0) : 0;
        }

        @Override
        public RemovalResult remove(UUID playerId, ItemKey item, int amount) {
            throw new AssertionError("readiness must never remove items");
        }
    };
    private final DeliveryReadinessQueryService readiness = new DeliveryReadinessQueryService(gateway);

    @Test
    void carriedAmount_ShouldCountTheConfiguredItem() {
        inventory.put(ItemKey.parse("oak_log"), 8);

        assertThat(readiness.carriedAmount(player, "oak_log")).isEqualTo(8);
        assertThat(readiness.carriedAmount(player, "OAK_LOG ")).isEqualTo(8);
        assertThat(readiness.carriedAmount(player, "cobblestone")).isZero();
    }

    @Test
    void carriedAmount_ShouldTreatInvalidItemsAsNotCarried() {
        assertThat(readiness.carriedAmount(player, "minecraft:oak_log")).isZero();
        assertThat(readiness.carriedAmount(player, " ")).isZero();
    }
}
