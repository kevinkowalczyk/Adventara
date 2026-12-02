package io.github.kevinkowalczyk.adventara.bukkit.gui.hub;

import static org.assertj.core.api.Assertions.assertThat;

import com.mojang.brigadier.CommandDispatcher;
import io.github.kevinkowalczyk.adventara.PlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceSidebarControl;
import io.github.kevinkowalczyk.adventara.bukkit.gui.guidance.GuidanceSidebarTexts;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuNavigator;
import io.github.kevinkowalczyk.adventara.bukkit.gui.navigation.MenuTarget;
import io.github.kevinkowalczyk.adventara.bukkit.gui.style.MenuFeedback;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MenuTestSupport;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitMenuTestBase;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;
import org.mockbukkit.mockbukkit.command.brigadier.PaperCommandsMock;

class HubMenuMockBukkitTest extends MockBukkitMenuTestBase {

    @Test
    void hubShowsBannerAndSectionTilesAndTogglesSidebar() {
        var player = server.addPlayer("HubViewer");
        var journal = new MenuTestSupport.RecordingOpener(MenuTarget.JOURNAL);
        var campaigns = new MenuTestSupport.RecordingOpener(MenuTarget.CAMPAIGNS);
        var skills = new MenuTestSupport.RecordingOpener(MenuTarget.SKILLS);
        var achievements = new MenuTestSupport.RecordingOpener(MenuTarget.ACHIEVEMENTS);
        MenuNavigator navigator = MenuTestSupport.navigator(
                journal, campaigns, skills, achievements);
        RecordingSidebar sidebar = new RecordingSidebar();
        AtomicInteger bannerOpens = new AtomicInteger();
        HubBannerProvider banner = new HubBannerProvider() {
            @Override
            public HubBanner banner(UUID playerId) {
                return new HubBanner("The First Steps",
                        new io.github.kevinkowalczyk.adventara.bukkit.gui.lore.LoreBuilder()
                                .text("Find your way.").build(), true);
            }

            @Override
            public void open(Player viewer) {
                bannerOpens.incrementAndGet();
            }
        };
        HubMenu menu = new HubMenu(player, navigator, sidebar, Optional.of(banner));
        menu.open(player);

        assertThat(openTop(player).getItem(13).getType()).isEqualTo(Material.WRITTEN_BOOK);
        assertThat(plainName(openTop(player).getItem(13))).contains("The First Steps");
        assertThat(plainName(openTop(player).getItem(28))).contains(MenuTarget.JOURNAL.label());
        assertThat(plainName(openTop(player).getItem(46))).contains("Off");
        click(player, 13, ClickType.LEFT);
        assertThat(bannerOpens).hasValue(1);
        click(player, 28, ClickType.LEFT);
        click(player, 30, ClickType.LEFT);
        click(player, 32, ClickType.LEFT);
        click(player, 34, ClickType.LEFT);
        assertThat(journal.opened()).containsExactly(player.getUniqueId());
        assertThat(campaigns.opened()).containsExactly(player.getUniqueId());
        assertThat(skills.opened()).containsExactly(player.getUniqueId());
        assertThat(achievements.opened()).containsExactly(player.getUniqueId());
        click(player, 46, ClickType.LEFT);
        assertThat(sidebar.isEnabled(player)).isTrue();
        assertThat(plainName(openTop(player).getItem(46))).contains("On");
    }

    @Test
    void adventaraCommandOpensTheHubTogglesTheSidebarAndAnswersTheConsole() throws Exception {
        PlayerMock player = server.addPlayer("CommandViewer");
        RecordingSidebar sidebar = new RecordingSidebar();
        var hub = new MenuTestSupport.RecordingOpener(MenuTarget.HUB);
        MenuNavigator navigator = MenuTestSupport.navigator(hub);
        PlatformTaskScheduler scheduler = new TestPlatformTaskScheduler();
        MenuFeedback feedback = MenuTestSupport.feedback();
        AdventaraCommand command = new AdventaraCommand(navigator, scheduler,
                List.of(new SidebarSubcommand(scheduler, sidebar, feedback)));
        PaperCommandsMock registrar = PaperCommandsMock.INSTANCE;
        registrar.newDispatcher();
        registrar.register(plugin.getPluginMeta(), command.createCommand(), null,
                command.aliases());
        CommandDispatcher<CommandSourceStack> dispatcher = registrar.getDispatcherInternal();

        assertThat(command.aliases()).containsExactly("adv");
        assertThat(dispatcher.execute("adventara", CommandSourceStackMock.from(player))).isEqualTo(1);
        assertThat(dispatcher.execute("adv", CommandSourceStackMock.from(player))).isEqualTo(1);
        assertThat(hub.opened()).containsExactly(player.getUniqueId(), player.getUniqueId());

        assertThat(dispatcher.execute("adventara sidebar on", CommandSourceStackMock.from(player))).isEqualTo(1);
        assertThat(sidebar.isEnabled(player)).isTrue();
        assertThat(plain(player.nextActionBar())).contains(GuidanceSidebarTexts.ENABLED);
        assertThat(dispatcher.execute("adventara sidebar toggle", CommandSourceStackMock.from(player)))
                .isEqualTo(1);
        assertThat(sidebar.isEnabled(player)).isFalse();
        assertThat(plain(player.nextActionBar())).contains(GuidanceSidebarTexts.DISABLED);

        assertThat(dispatcher.execute("adventara", CommandSourceStackMock.from(server.getConsoleSender())))
                .isZero();
        assertThat(plain(server.getConsoleSender().nextComponentMessage())).contains("Only players");
    }

    private static String plain(net.kyori.adventure.text.Component component) {
        return component == null ? ""
                : net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer
                        .plainText().serialize(component);
    }

    private static final class RecordingSidebar implements GuidanceSidebarControl {
        private boolean enabled;

        @Override
        public boolean enabled(Player player) {
            return enabled;
        }

        @Override
        public void setEnabled(Player player, boolean newValue) {
            enabled = newValue;
        }

        private boolean isEnabled(Player player) {
            return enabled(player);
        }
    }
}
