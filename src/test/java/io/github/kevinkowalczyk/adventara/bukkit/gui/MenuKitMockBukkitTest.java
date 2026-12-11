package io.github.kevinkowalczyk.adventara.bukkit.gui;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarArbiter;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarBlocker;
import io.github.kevinkowalczyk.adventara.bukkit.actionbar.ActionbarPriority;
import io.github.kevinkowalczyk.adventara.bukkit.gui.lore.Lore;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTabs;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuColor;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuItems;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuSounds;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MenuTestSupport;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitMenuTestBase;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

class MenuKitMockBukkitTest extends MockBukkitMenuTestBase {

    @Nested
    class Base {

        @Test
        void rendersFrameFillsPagesAndDispatchesOnlyBoundClicks() {
            // Arrange
            var player = server.addPlayer();
            AtomicInteger page = new AtomicInteger(-1);
            AtomicInteger clicks = new AtomicInteger();
            TestMenu menu = new TestMenu(page, clicks);

            // Act
            menu.open(player);

            // Assert
            assertThat(openTop(player).getSize()).isEqualTo(MenuLayout.SIZE);
            assertThat(openTop(player).getItem(0).getType())
                    .isEqualTo(Material.BLACK_STAINED_GLASS_PANE);
            assertThat(openTop(player).getItem(9).getType()).isEqualTo(Material.EMERALD);
            assertThat(openTop(player).getItem(10).getType()).isEqualTo(Material.DIAMOND);
            assertThat(plainName(openTop(player).getItem(MenuLayout.NEXT_PAGE)))
                    .isEqualTo("Next page ▶");

            // Act
            click(player, 10, ClickType.LEFT);
            click(player, MenuLayout.NEXT_PAGE, ClickType.LEFT);
            click(player, MenuLayout.NEXT_PAGE, ClickType.RIGHT);
            click(player, MenuLayout.BACK, ClickType.LEFT);
            click(player, MenuLayout.CLOSE, ClickType.LEFT);

            // Assert
            assertThat(clicks).hasValue(3);
            assertThat(page).hasValue(1);
        }
    }

    @Nested
    class Tabs {

        @Test
        void exposeTargetsAndMenuItemsKeepPlainNamesAndGlint() {
            // Arrange
            var player = server.addPlayer();
            var journalOpener = new MenuTestSupport.RecordingOpener(MenuTarget.JOURNAL);
            var campaignOpener = new MenuTestSupport.RecordingOpener(MenuTarget.CAMPAIGNS);
            var hubOpener = new MenuTestSupport.RecordingOpener(MenuTarget.HUB);
            var achievementOpener = new MenuTestSupport.RecordingOpener(MenuTarget.ACHIEVEMENTS);
            MenuNavigator navigator = MenuTestSupport.navigator(
                    journalOpener, campaignOpener, achievementOpener, hubOpener);
            TestMenu menu = new TestMenu(new AtomicInteger(), new AtomicInteger(), navigator, player);
            menu.open(player);

            // Assert
            assertThat(plainName(openTop(player).getItem(MenuLayout.HUB))).contains("Adventara");
            for (int slot : MenuLayout.SUB_TABS) {
                // Unused header slots show the frame filler and carry no action.
                assertThat(openTop(player).getItem(slot).getType())
                        .isEqualTo(Material.BLACK_STAINED_GLASS_PANE);
                assertThat(menu.actionAt(slot)).isEmpty();
            }
            for (int slot : MenuLayout.SECTION_TABS) {
                assertThat(openTop(player).getItem(slot)).isNotNull();
            }
            assertThat(plainName(openTop(player).getItem(5))).contains(MenuTarget.JOURNAL.label());
            assertThat(plainName(openTop(player).getItem(6))).contains(MenuTarget.CAMPAIGNS.label());
            assertThat(plainName(openTop(player).getItem(7))).contains(MenuTarget.SKILLS.label());
            assertThat(plainName(openTop(player).getItem(8))).contains(MenuTarget.ACHIEVEMENTS.label());
            assertThat(menu.actionAt(5)).isPresent();
            assertThat(menu.actionAt(7)).isEmpty();
            assertThat(menu.actionAt(MenuLayout.HUB)).isPresent();

            // Act
            click(player, MenuLayout.HUB, ClickType.LEFT);
            click(player, 5, ClickType.LEFT);
            click(player, 6, ClickType.LEFT);
            click(player, 8, ClickType.LEFT);

            // Assert
            assertThat(journalOpener.opened()).containsExactly(player.getUniqueId());
            assertThat(campaignOpener.opened()).containsExactly(player.getUniqueId());
            assertThat(achievementOpener.opened()).containsExactly(player.getUniqueId());
            assertThat(hubOpener.opened()).containsExactly(player.getUniqueId());
            assertThat(MenuItems.tab(Material.WRITABLE_BOOK, "Selected", true, Lore.empty())
                    .getItemMeta().getEnchantmentGlintOverride()).isTrue();
            assertThat(MenuItems.hidden(Material.PAPER).getType()).isEqualTo(Material.PAPER);
            assertThat(plainName(MenuItems.back())).contains("Back");
            assertThat(plainName(MenuItems.close())).contains("Close");
        }
    }

    @Nested
    class Feedback {

        @Test
        void actionbarFeedbackClaimsFeedbackPriorityAndSoundsUseRealPlayer() {
            // Arrange
            var player = server.addPlayer();
            DefaultListableBeanFactory blockerBeans = new DefaultListableBeanFactory();
            ActionbarArbiter arbiter = new ActionbarArbiter(
                    blockerBeans.getBeanProvider(ActionbarBlocker.class));
            MenuFeedback feedback = new MenuFeedback(arbiter);

            // Act
            feedback.success(player, "Saved");
            MenuSounds.open(player);

            // Assert
            var actionbar = player.nextActionBar();
            assertThat(actionbar).isNotNull();
            assertThat(net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
                    .plainText().serialize(actionbar)).contains("Saved");
            assertThat(player.getHeardSounds()).isNotEmpty();
            assertThat(arbiter.tryDisplay(player.getUniqueId(), ActionbarPriority.ABILITY)).isFalse();
        }
    }

    private static final class TestMenu extends AdventaraMenu {
        private final AtomicInteger page;
        private final AtomicInteger clicks;
        private final MenuNavigator navigator;
        private final org.bukkit.entity.Player viewer;

        private TestMenu(AtomicInteger page, AtomicInteger clicks) {
            this(page, clicks, null, null);
        }

        private TestMenu(AtomicInteger page, AtomicInteger clicks, MenuNavigator navigator,
                org.bukkit.entity.Player viewer) {
            super(Component.text("Test"));
            this.page = page;
            this.clicks = clicks;
            this.navigator = navigator;
            this.viewer = viewer;
        }

        @Override
        protected void draw() {
            fill(List.of(9), List.of(MenuItems.icon(Material.EMERALD, "Filled",
                    MenuColor.READY, Lore.empty())));
            if (navigator != null) {
                MenuTabs.render(this, navigator, viewer, MenuTarget.SKILLS);
            }
            set(10, MenuItems.icon(Material.DIAMOND, "Action", MenuColor.READY, Lore.empty()),
                    MenuAction.onLeft(clicks::incrementAndGet));
            set(MenuLayout.BACK, MenuItems.back(), MenuAction.onLeft(clicks::incrementAndGet));
            set(MenuLayout.CLOSE, MenuItems.close(), MenuAction.onLeft(clicks::incrementAndGet));
            pager(0, 1, page::set);
        }
    }
}
