package io.github.kevinkowalczyk.adventara.bukkit.commands;

import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.adventara;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.messages;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.run;
import static org.assertj.core.api.Assertions.assertThat;

import com.mojang.brigadier.CommandDispatcher;
import io.github.kevinkowalczyk.adventara.debug.PlayerDebugLogger;
import io.github.kevinkowalczyk.adventara.shared.application.port.outbound.DomainEventSubscriptions;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class DebugAdminSubcommandTest extends MockBukkitTestBase {

    private final PlayerDebugLogger logger = new PlayerDebugLogger(new DomainEventSubscriptions() {
        @Override
        public void register(Object subscriber) {
        }

        @Override
        public void unregister(Object subscriber) {
        }
    });
    private CommandDispatcher<CommandSourceStack> dispatcher;
    private PlayerMock steve;
    private ConsoleCommandSenderMock console;

    @BeforeEach
    void setUp() {
        dispatcher = adventara(new DebugAdminSubcommand(logger));
        steve = server.addPlayer("Steve");
        console = server.getConsoleSender();
    }

    @Test
    void switchesModesAndManagesSelectedPlayers() throws Exception {
        // Act
        run(dispatcher, "adventara admin debug selected", console);
        run(dispatcher, "adventara admin debug add steve", console);

        // Assert
        assertThat(logger.isEnabled(steve.getUniqueId())).isTrue();

        // Act
        run(dispatcher, "adventara admin debug remove Steve", console);

        // Assert
        assertThat(logger.isEnabled(steve.getUniqueId())).isFalse();

        // Act
        run(dispatcher, "adventara admin debug all", console);

        // Assert
        assertThat(logger.isEnabled(steve.getUniqueId())).isTrue();
        assertThat(messages(console)).containsExactly(
                "Player debug logging is limited to selected players.",
                "Added Steve to the selected debug players.",
                "Removed Steve from the selected debug players.",
                "Player debug logging is on for all players.");
    }

    @Test
    void explainsOfflinePlayersAndMissingArguments() throws Exception {
        // Act
        run(dispatcher, "adventara admin debug add Alex", console);
        run(dispatcher, "adventara admin debug", console);

        // Assert
        assertThat(messages(console)).containsExactly("Player Alex is not online.",
                "Usage: " + DebugAdminSubcommand.USAGE);
    }
}
