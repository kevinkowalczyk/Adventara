package io.github.kevinkowalczyk.adventara.delivery.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.delivery.application.port.outbound.PlayerItemGateway;
import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.delivery.domain.RemovalResult;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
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

    @Nested
    class CarriedAmount {

        @Test
        void countsTheConfiguredItem() {
            // Arrange
            inventory.put(ItemKey.parse("oak_log"), 8);

            // Act
            var carried = readiness.carriedAmount(player, "oak_log");
            var carriedWithPadding = readiness.carriedAmount(player, "OAK_LOG ");
            var carriedOtherItem = readiness.carriedAmount(player, "cobblestone");

            // Assert
            assertThat(carried).isEqualTo(8);
            assertThat(carriedWithPadding).isEqualTo(8);
            assertThat(carriedOtherItem).isZero();
        }

        @Test
        void treatsInvalidItemsAsNotCarried() {
            // Act
            var namespaced = readiness.carriedAmount(player, "minecraft:oak_log");
            var blank = readiness.carriedAmount(player, " ");

            // Assert
            assertThat(namespaced).isZero();
            assertThat(blank).isZero();
        }
    }
}
