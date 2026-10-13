package de.htwsaar.stl.adventara.quest.bukkit.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitMessages.plainMessage;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.testsupport.RecordingCommandPorts;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;

class QuestStatusCommandTest extends MockBukkitTestBase {

    @Test
    void validStatusDelegatesNeutralArgumentsAndUnknownQuestGetsFeedback() throws Exception {
        var port = new RecordingCommandPorts.QuestAdministration();
        var dispatcher = dispatcher(port);
        var player = server.addPlayer();
        var source = CommandSourceStackMock.from(player);
        assertThat(dispatcher.execute("questsStatus example ACTIVE", source)).isEqualTo(1);
        assertThat(port.calls).containsExactly(new RecordingCommandPorts.QuestAdministration.Call(
                player.getUniqueId(), "example", QuestStatus.ACTIVE));
        assertThat(plainMessage(player)).isNull();
        port.known = false;
        dispatcher.execute("questsStatus missing READY", source);
        assertThat(plainMessage(player)).isEqualTo("Unknown quest");
    }

    @Test
    void invalidOrMissingStatusAndConsoleDoNotInvokeThePort() throws Exception {
        var port = new RecordingCommandPorts.QuestAdministration();
        var dispatcher = dispatcher(port);
        var player = server.addPlayer();
        var source = CommandSourceStackMock.from(player);
        dispatcher.execute("questsStatus example active", source);
        assertThat(plainMessage(player)).isEqualTo("Illegal quest status");
        assertThatThrownBy(() -> dispatcher.execute("questsStatus example", source))
                .isInstanceOf(CommandSyntaxException.class);
        assertThat(dispatcher.execute("questsStatus example ACTIVE",
                CommandSourceStackMock.from(server.getConsoleSender()))).isZero();
        assertThat(port.calls).isEmpty();
    }

    private CommandDispatcher<CommandSourceStack> dispatcher(
            RecordingCommandPorts.QuestAdministration port) {
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        dispatcher.getRoot().addChild(new QuestStatusCommand(port).createCommand());
        return dispatcher;
    }
}
