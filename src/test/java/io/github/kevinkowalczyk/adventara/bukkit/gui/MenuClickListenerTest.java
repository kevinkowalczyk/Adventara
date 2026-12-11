package io.github.kevinkowalczyk.adventara.bukkit.gui;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuItems;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Clicks, drags and closes on a mocked Paper server, through the registered listener. */
class MenuClickListenerTest extends MockBukkitTestBase {

    private static final int BUTTON = 10;
    private static final int PLAYER_INVENTORY_SLOT = MenuLayout.SIZE + 5;

    private PlayerMock player;
    private TestMenu menu;

    @BeforeEach
    void setUp() {
        server.getPluginManager().registerEvents(new MenuClickListener(new TestPlatformTaskScheduler()), plugin);
        player = server.addPlayer();
        menu = new TestMenu();
        menu.open(player);
    }

    @Nested
    class Render {

        @Test
        void showsTheDrawnSlotsAndFrameEverywhereElse() {
            // Assert
            assertThat(menu.getInventory().getItem(BUTTON).getType()).isEqualTo(Material.EMERALD);
            assertThat(menu.getInventory().getItem(0)).isEqualTo(MenuItems.frame());
            assertThat(openTop(player).getHolder()).isSameAs(menu);
        }
    }

    @Nested
    class Click {

        @Test
        void runsTheBoundHandlerPerClickKindAndCancelsTheEvent() {
            // Act
            var left = click(player, BUTTON, ClickType.LEFT);
            var right = click(player, BUTTON, ClickType.RIGHT);
            var shift = click(player, BUTTON, ClickType.SHIFT_LEFT);

            // Assert
            assertThat(menu.clicks).containsExactly("left", "right");
            assertThat(left.isCancelled()).isTrue();
            assertThat(right.isCancelled()).isTrue();
            assertThat(shift.isCancelled()).isTrue();
        }

        @Test
        void cancelsUnsupportedClicksEmptySlotsAndThePlayersOwnInventory() {
            // Act
            var numberKey = click(player, BUTTON, ClickType.NUMBER_KEY);
            var empty = click(player, 0, ClickType.LEFT);
            var own = click(player, PLAYER_INVENTORY_SLOT, ClickType.SHIFT_LEFT);

            // Assert
            assertThat(menu.clicks).isEmpty();
            assertThat(numberKey.isCancelled()).isTrue();
            assertThat(empty.isCancelled()).isTrue();
            assertThat(own.isCancelled()).isTrue();
        }

        @Test
        void ignoresOtherInventories() {
            // Arrange
            player.closeInventory();
            player.openInventory(server.createInventory(null, 9));

            // Act
            var event = click(player, 1, ClickType.LEFT);

            // Assert
            assertThat(event.isCancelled()).isFalse();
            assertThat(menu.clicks).isEmpty();
        }
    }

    @Nested
    class Close {

        @Test
        void notifiesTheMenu() {
            // Act
            player.closeInventory();

            // Assert
            assertThat(menu.closedBy).containsExactly(player);
        }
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
