package io.github.kevinkowalczyk.adventara.skills.bukkit.commands;

import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.dispatcher;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.messages;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.run;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.suggestions;
import static org.assertj.core.api.Assertions.assertThat;

import com.mojang.brigadier.CommandDispatcher;
import io.github.kevinkowalczyk.adventara.skills.application.model.ActivationOutcome;
import io.github.kevinkowalczyk.adventara.skills.application.model.ActivationResult;
import io.github.kevinkowalczyk.adventara.skills.domain.ability.model.AbilityType;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingCommandPorts;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class AbilityCommandTest extends MockBukkitTestBase {

    private final RecordingCommandPorts.Activation activation = new RecordingCommandPorts.Activation();
    private CommandDispatcher<CommandSourceStack> dispatcher;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        dispatcher = dispatcher(new AbilityCommand(activation));
        player = server.addPlayer();
    }

    @Test
    void ability_ShouldActivateIgnoringCaseAndConfirm() throws Exception {
        assertThat(run(dispatcher, "ability super_breaker", player)).isEqualTo(1);

        assertThat(activation.calls).containsExactly(
                new RecordingCommandPorts.Activation.Call(player.getUniqueId(), AbilityType.SUPER_BREAKER));
        assertThat(messages(player)).containsExactly("Super Breaker activated.");
    }

    @Test
    void ability_ShouldExplainCooldownsLocksUnknownAbilitiesAndTheConsole() throws Exception {
        activation.outcome = new ActivationOutcome(ActivationResult.ON_COOLDOWN, Duration.ofSeconds(75));
        run(dispatcher, "ability SUPER_BREAKER", player);
        activation.outcome = ActivationOutcome.of(ActivationResult.LOCKED);
        run(dispatcher, "ability super_breaker", player);
        run(dispatcher, "ability fireball", player);

        assertThat(messages(player)).containsExactly(
                "Super Breaker is ready again in 1:15.",
                "Super Breaker is not unlocked at your level yet.",
                "Unknown ability fireball.");
        assertThat(run(dispatcher, "ability super_breaker", server.getConsoleSender())).isZero();
        assertThat(messages(server.getConsoleSender())).containsExactly("Only players can use this command.");
    }

    @Test
    void ability_ShouldSuggestActivatableAbilitiesInLowerCase() {
        assertThat(suggestions(dispatcher, "ability ", player)).containsExactly("super_breaker");
    }
}
