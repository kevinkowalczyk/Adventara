package io.github.kevinkowalczyk.adventara.quest.rewards.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.shared.domain.model.ItemKey;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItemEnchantment;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Builds and grants reward items on a mocked Paper server. */
class BukkitInventoryRewardAdapterTest extends MockBukkitTestBase {

    private static final RewardItem BREAD = RewardItem.plain("bread", new ItemKey("minecraft:bread"));
    private static final RewardItem EXCALIBUR = new RewardItem("excalibur", new ItemKey("minecraft:netherite_sword"),
            Optional.of("Excalibur"), List.of(new RewardItemEnchantment("minecraft:sharpness", 5),
                    new RewardItemEnchantment("minecraft:unbreaking", 5)));

    private PlayerMock player;
    private final BukkitRewardItemFactory factory = new BukkitRewardItemFactory();
    private final BukkitInventoryRewardAdapter adapter = new BukkitInventoryRewardAdapter(factory);

    @BeforeEach
    void setUp() {
        player = server.addPlayer();
    }

    @Nested
    class Factory {

        @Test
        void appliesNameAndEnchantmentsBeyondTheVanillaMaximum() {
            // Act
            ItemStack sword = factory.create(EXCALIBUR, 1).orElseThrow().getFirst();

            // Assert
            assertThat(sword.getType()).isEqualTo(Material.NETHERITE_SWORD);
            assertThat(plainName(sword)).isEqualTo("Excalibur");
            assertThat(sword.getEnchantmentLevel(Enchantment.SHARPNESS)).isEqualTo(5);
            assertThat(sword.getEnchantmentLevel(Enchantment.UNBREAKING)).isEqualTo(5);
        }

        @Test
        void splitsAmountsIntoFullStacks() {
            // Act
            var breadStacks = factory.create(BREAD, 70).orElseThrow();
            var swordStacks = factory.create(EXCALIBUR, 3).orElseThrow();

            // Assert
            assertThat(breadStacks).extracting(ItemStack::getAmount)
                    .containsExactly(64, 6);
            assertThat(swordStacks).extracting(ItemStack::getAmount)
                    .containsExactly(1, 1, 1);
        }

        @Test
        void rejectsItemsAndEnchantmentsUnknownToTheServer() {
            // Act
            var unknownItem = factory.create(RewardItem.plain("rock", new ItemKey("minecraft:moon_rock")), 1);
            var unknownEnchantment = factory.create(new RewardItem("odd", new ItemKey("minecraft:bread"), Optional.empty(),
                    List.of(new RewardItemEnchantment("minecraft:durability", 1))), 1);

            // Assert
            assertThat(unknownItem).isEmpty();
            assertThat(unknownEnchantment).isEmpty();
        }
    }

    @Nested
    class GrantItems {

        @Test
        void putsEveryStackIntoTheInventory() {
            // Act
            var result = adapter.grantItems(player.getUniqueId(), BREAD, 70);

            // Assert
            assertThat(result.status()).isEqualTo(RewardDeliveryStatus.SUCCESS);
            assertThat(count(Material.BREAD)).isEqualTo(70);
        }

        @Test
        void dropsWhatDoesNotFitAtThePlayer() {
            // Arrange
            // MockBukkit's addItem also fills armor and off-hand slots, so every slot is occupied here.
            ItemStack[] full = new ItemStack[player.getInventory().getContents().length];
            Arrays.fill(full, new ItemStack(Material.STONE, 64));
            player.getInventory().setContents(full);

            // Act
            var result = adapter.grantItems(player.getUniqueId(), EXCALIBUR, 2);

            // Assert
            assertThat(result.status()).isEqualTo(RewardDeliveryStatus.SUCCESS);
            assertThat(player.getWorld().getEntitiesByClass(Item.class)).hasSize(2)
                    .allSatisfy(item -> assertThat(item.getItemStack().getType()).isEqualTo(Material.NETHERITE_SWORD));
        }

        @Test
        void reportsUnknownItemsAndOfflinePlayers() {
            // Act
            var unknown = adapter.grantItems(player.getUniqueId(),
                    RewardItem.plain("rock", new ItemKey("minecraft:moon_rock")), 1);
            var offline = adapter.grantItems(UUID.randomUUID(), BREAD, 1);
            var check = adapter.checkPlayer(player.getUniqueId());

            // Assert
            assertThat(unknown.status()).isEqualTo(RewardDeliveryStatus.REJECTED);
            assertThat(unknown.detail()).contains("rock");
            assertThat(offline.status()).isEqualTo(RewardDeliveryStatus.PLAYER_UNAVAILABLE);
            assertThat(check.status()).isEqualTo(RewardDeliveryStatus.SUCCESS);
        }
    }

    private int count(Material material) {
        return Arrays.stream(player.getInventory().getContents())
                .filter(Objects::nonNull)
                .filter(stack -> stack.getType() == material)
                .mapToInt(ItemStack::getAmount)
                .sum();
    }
}
