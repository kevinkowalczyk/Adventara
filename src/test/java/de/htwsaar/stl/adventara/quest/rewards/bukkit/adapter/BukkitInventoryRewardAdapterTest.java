package de.htwsaar.stl.adventara.quest.rewards.bukkit.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.delivery.domain.ItemKey;
import de.htwsaar.stl.adventara.quest.rewards.application.model.RewardDeliveryStatus;
import de.htwsaar.stl.adventara.quest.rewards.domain.RewardItem;
import de.htwsaar.stl.adventara.quest.rewards.domain.RewardItemEnchantment;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Builds and grants reward items on a mocked Paper server. */
class BukkitInventoryRewardAdapterTest {

    private static final RewardItem BREAD = RewardItem.plain("bread", new ItemKey("minecraft:bread"));
    private static final RewardItem EXCALIBUR = new RewardItem("excalibur", new ItemKey("minecraft:netherite_sword"),
            Optional.of("Excalibur"), List.of(new RewardItemEnchantment("minecraft:sharpness", 5),
                    new RewardItemEnchantment("minecraft:unbreaking", 5)));

    private ServerMock server;
    private PlayerMock player;
    private final BukkitRewardItemFactory factory = new BukkitRewardItemFactory();
    private final BukkitInventoryRewardAdapter adapter = new BukkitInventoryRewardAdapter(factory);

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void factory_ShouldApplyNameAndEnchantmentsBeyondTheVanillaMaximum() {
        ItemStack sword = factory.create(EXCALIBUR, 1).orElseThrow().getFirst();

        assertThat(sword.getType()).isEqualTo(Material.NETHERITE_SWORD);
        assertThat(sword.getItemMeta().displayName()).isEqualTo(Component.text("Excalibur"));
        assertThat(sword.getEnchantmentLevel(Enchantment.SHARPNESS)).isEqualTo(5);
        assertThat(sword.getEnchantmentLevel(Enchantment.UNBREAKING)).isEqualTo(5);
    }

    @Test
    void factory_ShouldSplitAmountsIntoFullStacks() {
        assertThat(factory.create(BREAD, 70).orElseThrow()).extracting(ItemStack::getAmount)
                .containsExactly(64, 6);
        assertThat(factory.create(EXCALIBUR, 3).orElseThrow()).extracting(ItemStack::getAmount)
                .containsExactly(1, 1, 1);
    }

    @Test
    void factory_ShouldRejectItemsAndEnchantmentsUnknownToTheServer() {
        assertThat(factory.create(RewardItem.plain("rock", new ItemKey("minecraft:moon_rock")), 1)).isEmpty();
        assertThat(factory.create(new RewardItem("odd", new ItemKey("minecraft:bread"), Optional.empty(),
                List.of(new RewardItemEnchantment("minecraft:durability", 1))), 1)).isEmpty();
    }

    @Test
    void grantItems_ShouldPutEveryStackIntoTheInventory() {
        var result = adapter.grantItems(player.getUniqueId(), BREAD, 70);

        assertThat(result.status()).isEqualTo(RewardDeliveryStatus.SUCCESS);
        assertThat(count(Material.BREAD)).isEqualTo(70);
    }

    @Test
    void grantItems_ShouldDropWhatDoesNotFitAtThePlayer() {
        // MockBukkit's addItem also fills armor and off-hand slots, so every slot is occupied here.
        ItemStack[] full = new ItemStack[player.getInventory().getContents().length];
        Arrays.fill(full, new ItemStack(Material.STONE, 64));
        player.getInventory().setContents(full);

        var result = adapter.grantItems(player.getUniqueId(), EXCALIBUR, 2);

        assertThat(result.status()).isEqualTo(RewardDeliveryStatus.SUCCESS);
        assertThat(player.getWorld().getEntitiesByClass(Item.class)).hasSize(2)
                .allSatisfy(item -> assertThat(item.getItemStack().getType()).isEqualTo(Material.NETHERITE_SWORD));
    }

    @Test
    void grantItems_ShouldReportUnknownItemsAndOfflinePlayers() {
        var unknown = adapter.grantItems(player.getUniqueId(),
                RewardItem.plain("rock", new ItemKey("minecraft:moon_rock")), 1);
        var offline = adapter.grantItems(UUID.randomUUID(), BREAD, 1);

        assertThat(unknown.status()).isEqualTo(RewardDeliveryStatus.FAILED);
        assertThat(unknown.detail()).contains("rock");
        assertThat(offline.status()).isEqualTo(RewardDeliveryStatus.PLAYER_UNAVAILABLE);
        assertThat(adapter.checkPlayer(player.getUniqueId()).status()).isEqualTo(RewardDeliveryStatus.SUCCESS);
    }

    private int count(Material material) {
        return Arrays.stream(player.getInventory().getContents())
                .filter(Objects::nonNull)
                .filter(stack -> stack.getType() == material)
                .mapToInt(ItemStack::getAmount)
                .sum();
    }
}
