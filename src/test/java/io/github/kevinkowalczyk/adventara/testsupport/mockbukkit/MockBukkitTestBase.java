package io.github.kevinkowalczyk.adventara.testsupport.mockbukkit;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;
import org.mockbukkit.mockbukkit.simulate.entity.PlayerSimulation;

/**
 * Shared lifecycle and small assertion helpers for MockBukkit adapter tests.
 *
 * <p>MockBukkit keeps one global server, so every subclass holds the {@value #MOCKBUKKIT} resource
 * lock and never runs at the same time as another MockBukkit test.
 */
@ResourceLock(MockBukkitTestBase.MOCKBUKKIT)
public abstract class MockBukkitTestBase {

    /** The JUnit resource lock shared by every test that starts the global MockBukkit server. */
    public static final String MOCKBUKKIT = "mockbukkit";

    private static final PlainTextComponentSerializer PLAIN_TEXT =
            PlainTextComponentSerializer.plainText();

    protected ServerMock server;
    protected PluginMock plugin;

    @BeforeEach
    protected void startMockBukkit() {
        server = MockBukkit.mock();
        plugin = PluginMock.builder().build();
    }

    @AfterEach
    protected void stopMockBukkit() {
        MockBukkit.unmock();
    }

    private int playerCount;

    /**
     * Adds a player whose entity-scheduler tasks can be cancelled; use it for adapters that cancel
     * repeating or delayed tasks (wayfinder, countdowns, bossbars).
     */
    protected PlayerMock addSchedulingPlayer() {
        PlayerMock player = new SchedulingPlayerMock(server, "Player" + playerCount++);
        server.addPlayer(player);
        return player;
    }

    protected static String plainName(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        Component name = meta.displayName();
        return name == null ? "" : PLAIN_TEXT.serialize(name);
    }

    protected static List<String> plainLore(ItemStack item) {
        List<Component> lore = item.getItemMeta().lore();
        return lore == null ? List.of() : lore.stream().map(PLAIN_TEXT::serialize).toList();
    }

    protected InventoryClickEvent click(PlayerMock player, int rawSlot, ClickType clickType) {
        return new PlayerSimulation(player).simulateInventoryClick(
                player.getOpenInventory(), clickType, rawSlot);
    }

    protected Inventory openTop(Player player) {
        return player.getOpenInventory().getTopInventory();
    }
}
