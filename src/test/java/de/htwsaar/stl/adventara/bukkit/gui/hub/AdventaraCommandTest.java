package de.htwsaar.stl.adventara.bukkit.gui.hub;

import static de.htwsaar.stl.adventara.testsupport.mockbukkit.CommandTestSupport.accepts;
import static de.htwsaar.stl.adventara.testsupport.mockbukkit.CommandTestSupport.adventara;
import static de.htwsaar.stl.adventara.testsupport.mockbukkit.CommandTestSupport.messages;
import static de.htwsaar.stl.adventara.testsupport.mockbukkit.CommandTestSupport.run;
import static de.htwsaar.stl.adventara.testsupport.mockbukkit.CommandTestSupport.visibleChildren;
import static org.assertj.core.api.Assertions.assertThat;

import de.htwsaar.stl.adventara.bukkit.commands.AdventaraPermissions;
import de.htwsaar.stl.adventara.debug.PlayerDebugLogger;
import de.htwsaar.stl.adventara.debug.bukkit.DebugAdminSubcommand;
import de.htwsaar.stl.adventara.quest.bukkit.commands.TargetsAdminSubcommand;
import de.htwsaar.stl.adventara.shared.application.port.DomainEventSubscriptions;
import de.htwsaar.stl.adventara.testsupport.TestQuestSourceCatalog;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import org.junit.jupiter.api.BeforeEach;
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
        dispatcher = adventara(new TargetsAdminSubcommand(TestQuestSourceCatalog.vanilla()),
                new DebugAdminSubcommand(new PlayerDebugLogger(subscriptions)));
    }

    @Test
    void help_ShouldListPlayerCommandsAndOnlyMentionAdminForPermittedSenders() throws Exception {
        PlayerMock player = server.addPlayer();

        assertThat(run(dispatcher, "adventara help", player)).isEqualTo(1);
        assertThat(messages(player)).anyMatch(line -> line.contains("/ability <ability>"))
                .noneMatch(line -> line.contains("admin"));

        player.setOp(true);
        run(dispatcher, "adventara help", player);
        assertThat(messages(player)).anyMatch(line -> line.contains("/adventara admin"));
    }

    @Test
    void admin_ShouldBeHiddenWithoutPermissionAndListOnlyPermittedSubcommands() throws Exception {
        PlayerMock player = server.addPlayer();

        assertThat(accepts(dispatcher, "adventara admin", player)).isFalse();
        assertThat(visibleChildren(dispatcher, "adventara", player)).containsExactly("help");

        player.addAttachment(plugin, AdventaraPermissions.TARGETS, true);
        assertThat(visibleChildren(dispatcher, "adventara", player)).containsExactly("admin", "help");
        assertThat(visibleChildren(dispatcher, "adventara admin", player)).containsExactly("targets");
        assertThat(run(dispatcher, "adventara admin", player)).isEqualTo(1);
        assertThat(messages(player)).anyMatch(line -> line.contains("admin targets"))
                .noneMatch(line -> line.contains("admin debug"));
    }

    @Test
    void admin_ShouldBeAvailableToOperatorsAndTheConsoleThroughThePermissionParent() {
        PlayerMock operator = server.addPlayer();
        operator.setOp(true);

        assertThat(visibleChildren(dispatcher, "adventara admin", operator)).containsExactly("debug", "targets");
        assertThat(accepts(dispatcher, "adventara admin debug all", server.getConsoleSender())).isTrue();
    }
}
