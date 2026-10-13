package de.htwsaar.stl.adventara.bukkit.gui;

import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.bukkit.gui.style.MenuItems;
import de.htwsaar.stl.adventara.testsupport.TestPlatformTaskScheduler;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

/** Clicks, drags and closes on a mocked Paper server, through the registered listener. */
class MenuClickListenerTest {

    private static final int BUTTON = 10;
    private static final int PLAYER_INVENTORY_SLOT = MenuLayout.SIZE + 5;

    private ServerMock server;
    private PlayerMock player;
    private TestMenu menu;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        PluginMock plugin = PluginMock.builder().build();
        server.getPluginManager().registerEvents(new MenuClickListener(new TestPlatformTaskScheduler()), plugin);
        player = server.addPlayer();
        menu = new TestMenu();
        menu.open(player);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void render_ShouldShowTheDrawnSlotsAndFrameEverywhereElse() {
        assertThat(menu.getInventory().getItem(BUTTON).getType()).isEqualTo(Material.EMERALD);
        assertThat(menu.getInventory().getItem(0)).isEqualTo(MenuItems.frame());
        assertThat(player.getOpenInventory().getTopInventory().getHolder()).isSameAs(menu);
    }

    @Test
    void click_ShouldRunTheBoundHandlerPerClickKindAndCancelTheEvent() {
        var left = click(ClickType.LEFT, BUTTON);
        var right = click(ClickType.RIGHT, BUTTON);
        var shift = click(ClickType.SHIFT_LEFT, BUTTON);

        assertThat(menu.clicks).containsExactly("left", "right");
        assertThat(left.isCancelled()).isTrue();
        assertThat(right.isCancelled()).isTrue();
        assertThat(shift.isCancelled()).isTrue();
    }

    @Test
    void click_ShouldCancelUnsupportedClicksEmptySlotsAndThePlayersOwnInventory() {
        var numberKey = click(ClickType.NUMBER_KEY, BUTTON);
        var empty = click(ClickType.LEFT, 0);
        var own = click(ClickType.SHIFT_LEFT, PLAYER_INVENTORY_SLOT);

        assertThat(menu.clicks).isEmpty();
        assertThat(numberKey.isCancelled()).isTrue();
        assertThat(empty.isCancelled()).isTrue();
        assertThat(own.isCancelled()).isTrue();
    }

    @Test
    void click_ShouldIgnoreOtherInventories() {
        player.closeInventory();
        player.openInventory(server.createInventory(null, 9));

        var event = click(ClickType.LEFT, 1);

        assertThat(event.isCancelled()).isFalse();
        assertThat(menu.clicks).isEmpty();
    }

    @Test
    void close_ShouldNotifyTheMenu() {
        player.closeInventory();

        assertThat(menu.closedBy).containsExactly(player);
    }

    private org.bukkit.event.inventory.InventoryClickEvent click(ClickType type, int rawSlot) {
        return player.simulateInventoryClick(player.getOpenInventory(), type, rawSlot);
    }

    private static final class TestMenu extends AdventaraMenu {

        private final List<String> clicks = new ArrayList<>();
        private final List<Player> closedBy = new ArrayList<>();

        private TestMenu() {
            super(Component.text("Test"));
        }

        @Override
        protected void draw() {
            set(BUTTON, new ItemStack(Material.EMERALD), MenuAction.builder()
                    .left("Buy", () -> clicks.add("left"))
                    .on(ClickKind.RIGHT, null, () -> clicks.add("right"))
                    .build());
        }

        @Override
        public void onClose(Player player) {
            closedBy.add(player);
        }
    }
}
