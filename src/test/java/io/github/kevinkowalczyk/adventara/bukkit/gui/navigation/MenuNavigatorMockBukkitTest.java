package io.github.kevinkowalczyk.adventara.bukkit.gui.navigation;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MenuTestSupport;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.junit.jupiter.api.Test;

class MenuNavigatorMockBukkitTest extends MockBukkitTestBase {

    @Test
    void navigatorSelectsOpenersByTargetAndOrdersOnlySectionMenus() {
        Player player = server.addPlayer("NavigatorViewer");
        var campaigns = new MenuTestSupport.RecordingOpener(MenuTarget.CAMPAIGNS);
        var hub = new MenuTestSupport.RecordingOpener(MenuTarget.HUB);
        var journal = new MenuTestSupport.RecordingOpener(MenuTarget.JOURNAL);
        MenuNavigator navigator = MenuTestSupport.navigator(campaigns, hub, journal);

        navigator.open(player, MenuTarget.CAMPAIGNS);
        navigator.open(player.getUniqueId(), MenuTarget.JOURNAL);

        assertThat(campaigns.opened()).containsExactly(player.getUniqueId());
        assertThat(journal.opened()).containsExactly(player.getUniqueId());
        assertThat(navigator.sections()).extracting(MenuOpener::target)
                .containsExactly(MenuTarget.JOURNAL, MenuTarget.CAMPAIGNS);
        assertThat(navigator.opener(MenuTarget.HUB)).contains(hub);
    }

    @Test
    void missingTargetUsesTheMenuFeedbackActionbar() {
        PlayerMock player = server.addPlayer("MissingMenuViewer");
        MenuNavigator navigator = MenuTestSupport.navigator();

        navigator.open(player, MenuTarget.ACHIEVEMENTS);

        assertThat(PlainTextComponentSerializer.plainText()
                .serialize(player.nextActionBar())).isEqualTo("This menu is not available.");
    }
}
