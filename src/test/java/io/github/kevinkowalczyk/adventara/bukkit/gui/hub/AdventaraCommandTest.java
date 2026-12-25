package io.github.kevinkowalczyk.adventara.bukkit.gui.hub;

import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.accepts;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.adventara;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.messages;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.run;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.visibleChildren;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.bukkit.commands.AdventaraPermissions;
import io.github.kevinkowalczyk.adventara.debug.PlayerDebugLogger;
import io.github.kevinkowalczyk.adventara.bukkit.commands.DebugAdminSubcommand;
import io.github.kevinkowalczyk.adventara.quest.bukkit.commands.TargetsAdminSubcommand;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.testsupport.TestGameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class AdventaraCommandTest extends MockBukkitTestBase {

    private com.mojang.brigadier.CommandDispatcher<io.papermc.paper.command.brigadier.CommandSourceStack> dispatcher;

    @BeforeEach
    void setUp() {
        DomainEventSubscriptions subscriptions = new DomainEventSubscriptions() {
            @Override
            public void register(Object subscriber) {
            }

            @Override
            public void unregister(Object subscriber) {
            }
        };
        dispatcher = adventara(new TargetsAdminSubcommand(TestGameplaySourceCatalog.vanilla()),
                new DebugAdminSubcommand(new PlayerDebugLogger(subscriptions)));
    }

    @Nested
    class Help {

        @Test
        void listsPlayerCommandsAndOnlyMentionsAdminForPermittedSenders() throws Exception {
            // Arrange
            PlayerMock player = server.addPlayer();

            // Act
            int result = run(dispatcher, "adventara help", player);

            // Assert
            assertThat(result).isEqualTo(1);
            assertThat(messages(player)).anyMatch(line -> line.contains("/ability <ability>"))
                    .noneMatch(line -> line.contains("admin"));

            // Act
            player.setOp(true);
            run(dispatcher, "adventara help", player);

            // Assert
            assertThat(messages(player)).anyMatch(line -> line.contains("/adventara admin"));
        }
    }

    @Nested
    class Admin {

        @Test
        void isHiddenWithoutPermissionAndListsOnlyPermittedSubcommands() throws Exception {
            // Arrange
            PlayerMock player = server.addPlayer();

            // Act
            boolean accepted = accepts(dispatcher, "adventara admin", player);

            // Assert
            assertThat(accepted).isFalse();
            assertThat(visibleChildren(dispatcher, "adventara", player)).containsExactly("help");

            // Act
            player.addAttachment(plugin, AdventaraPermissions.TARGETS, true);

            // Assert
            assertThat(visibleChildren(dispatcher, "adventara", player)).containsExactly("admin", "help");
            assertThat(visibleChildren(dispatcher, "adventara admin", player)).containsExactly("targets");

            // Act
            int result = run(dispatcher, "adventara admin", player);

            // Assert
            assertThat(result).isEqualTo(1);
            assertThat(messages(player)).anyMatch(line -> line.contains("admin targets"))
                    .noneMatch(line -> line.contains("admin debug"));
        }

        @Test
        void isAvailableToOperatorsAndTheConsoleThroughThePermissionParent() {
            // Arrange
            PlayerMock operator = server.addPlayer();
            operator.setOp(true);

            // Act
            var children = visibleChildren(dispatcher, "adventara admin", operator);

            // Assert
            assertThat(children).containsExactly("debug", "targets");
            assertThat(accepts(dispatcher, "adventara admin debug all", server.getConsoleSender())).isTrue();
        }
    }
}
