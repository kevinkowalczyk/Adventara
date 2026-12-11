package io.github.kevinkowalczyk.adventara.bukkit.gui.navigation;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MenuTestSupport;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class MenuNavigatorMockBukkitTest extends MockBukkitTestBase {

    @Nested
    class Open {

        @Test
        void selectsOpenersByTargetAndOrdersOnlySectionMenus() {
            // Arrange
            Player player = server.addPlayer("NavigatorViewer");
            var campaigns = new MenuTestSupport.RecordingOpener(MenuTarget.CAMPAIGNS);
            var hub = new MenuTestSupport.RecordingOpener(MenuTarget.HUB);
            var journal = new MenuTestSupport.RecordingOpener(MenuTarget.JOURNAL);
            MenuNavigator navigator = MenuTestSupport.navigator(campaigns, hub, journal);

            // Act
            navigator.open(player, MenuTarget.CAMPAIGNS);
            navigator.open(player.getUniqueId(), MenuTarget.JOURNAL);

            // Assert
            assertThat(campaigns.opened()).containsExactly(player.getUniqueId());
            assertThat(journal.opened()).containsExactly(player.getUniqueId());
            assertThat(navigator.sections()).extracting(MenuOpener::target)
                    .containsExactly(MenuTarget.JOURNAL, MenuTarget.CAMPAIGNS);
            assertThat(navigator.opener(MenuTarget.HUB)).contains(hub);
        }
    }

    @Nested
    class MissingTarget {

        @Test
        void usesTheMenuFeedbackActionbar() {
            // Arrange
            PlayerMock player = server.addPlayer("MissingMenuViewer");
            MenuNavigator navigator = MenuTestSupport.navigator();

            // Act
            navigator.open(player, MenuTarget.ACHIEVEMENTS);

            // Assert
            assertThat(PlainTextComponentSerializer.plainText()
                    .serialize(player.nextActionBar())).isEqualTo("This menu is not available.");
        }
    }
}
