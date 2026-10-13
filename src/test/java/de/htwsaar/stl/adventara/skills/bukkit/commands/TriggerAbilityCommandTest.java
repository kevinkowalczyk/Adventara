package de.htwsaar.stl.adventara.skills.bukkit.commands;

import static org.assertj.core.api.Assertions.assertThat;
import static de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitMessages.plainMessage;

import com.mojang.brigadier.CommandDispatcher;
import de.htwsaar.stl.adventara.skills.application.model.ActivationOutcome;
import de.htwsaar.stl.adventara.skills.application.model.ActivationResult;
import de.htwsaar.stl.adventara.skills.domain.ability.model.AbilityType;
import de.htwsaar.stl.adventara.testsupport.RecordingCommandPorts;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.CommandSourceStackMock;

class TriggerAbilityCommandTest extends MockBukkitTestBase {

    @Test
    void activationParsesCaseInsensitivelyAndFormatsEveryOutcome() throws Exception {
        var port = new RecordingCommandPorts.Activation();
        var dispatcher = dispatcher(port);
        var player = server.addPlayer();
        var source = CommandSourceStackMock.from(player);
        dispatcher.execute("ability activate super_breaker", source);
        assertThat(port.calls).containsExactly(new RecordingCommandPorts.Activation.Call(
                player.getUniqueId(), AbilityType.SUPER_BREAKER));
        assertThat(plainMessage(player)).isEqualTo("Ability activated!");
        port.outcome = ActivationOutcome.of(ActivationResult.LOCKED);
        dispatcher.execute("ability activate SUPER_BREAKER", source);
        assertThat(plainMessage(player)).isEqualTo("This ability isn't unlocked on your current Level.");
        port.outcome = new ActivationOutcome(ActivationResult.ON_COOLDOWN, Duration.ofSeconds(65));
        dispatcher.execute("ability activate SUPER_BREAKER", source);
        assertThat(plainMessage(player)).isEqualTo("Only 1:05 remaining Cooldown.");
        port.outcome = ActivationOutcome.of(ActivationResult.ABILITY_NOT_FOUND);
        dispatcher.execute("ability activate SUPER_BREAKER", source);
        assertThat(plainMessage(player)).isEqualTo("SUPER_BREAKER cant be activated.");
    }

    @Test
    void invalidAbilityAndConsoleGiveFeedbackWithoutActivating() throws Exception {
        var port = new RecordingCommandPorts.Activation();
        var dispatcher = dispatcher(port);
        var player = server.addPlayer();
        assertThat(dispatcher.execute("ability activate unknown", CommandSourceStackMock.from(player)))
                .isZero();
        assertThat(plainMessage(player)).isEqualTo("Unknown Ability: unknown");
        var console = server.getConsoleSender();
        assertThat(dispatcher.execute("ability activate SUPER_BREAKER", CommandSourceStackMock.from(console)))
                .isZero();
        assertThat(plainMessage(console)).isEqualTo("Only players can activate Abilities!");
        assertThat(port.calls).isEmpty();
    }

    @Test
    void suggestionsComeFromTheActivationPort() throws Exception {
        var dispatcher = dispatcher(new RecordingCommandPorts.Activation());
        var source = CommandSourceStackMock.from(server.addPlayer());
        var suggestions = dispatcher.getCompletionSuggestions(
                dispatcher.parse("ability activate ", source)).get();
        assertThat(suggestions.getList()).extracting(value -> value.getText())
                .containsExactly("SUPER_BREAKER");
    }

    private CommandDispatcher<CommandSourceStack> dispatcher(RecordingCommandPorts.Activation port) {
        var dispatcher = new CommandDispatcher<CommandSourceStack>();
        dispatcher.getRoot().addChild(new TriggerAbilityCommand(port).createCommand());
        return dispatcher;
    }
}
