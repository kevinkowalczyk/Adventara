package io.github.kevinkowalczyk.adventara.delivery.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.delivery.domain.RemovalResult;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BukkitPlayerItemGatewayTest extends MockBukkitTestBase {
    private final BukkitPlayerItemGateway gateway = new BukkitPlayerItemGateway();
    private PlayerMock player;

    @BeforeEach
    void addPlayer() {
        player = server.addPlayer();
    }

    @Nested
    class Count {

        @Test
        void includesEveryStorageStackAndExcludesArmorAndOffhand() {
            // The contract counts getStorageContents(); armor and off-hand are separate equipment slots.
            // Arrange
            player.getInventory().setItem(0, new ItemStack(Material.BREAD, 12));
            player.getInventory().setItem(35, new ItemStack(Material.BREAD, 7));
            player.getInventory().setHelmet(new ItemStack(Material.BREAD));
            player.getInventory().setItemInOffHand(new ItemStack(Material.BREAD));

            // Act
            var bread = gateway.count(player.getUniqueId(), new ItemKey("minecraft:bread"));
            var otherPlayer = gateway.count(UUID.randomUUID(), new ItemKey("minecraft:bread"));
            var unknownItem = gateway.count(player.getUniqueId(), new ItemKey("minecraft:moon_rock"));

            // Assert
            assertThat(bread).isEqualTo(19);
            assertThat(otherPlayer).isZero();
            assertThat(unknownItem).isZero();
        }
    }

    @Nested
    class Remove {

        @Test
        void consumesAcrossStacksAndLeavesTheRemainder() {
            // Arrange
            player.getInventory().setItem(0, new ItemStack(Material.BREAD, 5));
            player.getInventory().setItem(35, new ItemStack(Material.BREAD, 8));

            // Act
            var result = gateway.remove(player.getUniqueId(), new ItemKey("minecraft:bread"), 7);

            // Assert
            assertThat(result).isEqualTo(RemovalResult.REMOVED);
            assertThat(player.getInventory().getItem(0)).isNull();
            assertThat(player.getInventory().getItem(35).getAmount()).isEqualTo(6);
            assertThat(gateway.count(player.getUniqueId(), new ItemKey("minecraft:bread"))).isEqualTo(6);
        }

        @Test
        void insufficientOrInvalidRemovalDoesNotChangeTheInventory() {
            // Arrange
            player.getInventory().setItem(2, new ItemStack(Material.BREAD, 3));
            ItemKey bread = new ItemKey("minecraft:bread");

            // Act
            var notEnough = gateway.remove(player.getUniqueId(), bread, 4);
            var zeroAmount = gateway.remove(player.getUniqueId(), bread, 0);
            var unavailable = gateway.remove(UUID.randomUUID(), bread, 1);

            // Assert
            assertThat(notEnough).isEqualTo(RemovalResult.NOT_ENOUGH_ITEMS);
            assertThat(zeroAmount).isEqualTo(RemovalResult.NOT_ENOUGH_ITEMS);
            assertThat(unavailable).isEqualTo(RemovalResult.PLAYER_NOT_AVAILABLE);
            assertThat(player.getInventory().getItem(2).getAmount()).isEqualTo(3);
        }
    }
}
