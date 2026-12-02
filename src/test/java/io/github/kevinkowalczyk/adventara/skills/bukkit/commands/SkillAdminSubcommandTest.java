package io.github.kevinkowalczyk.adventara.skills.bukkit.commands;

import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.accepts;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.adventara;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.messages;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.run;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.suggestions;
import static org.assertj.core.api.Assertions.assertThat;

import com.mojang.brigadier.CommandDispatcher;
import io.github.kevinkowalczyk.adventara.skills.application.model.SkillProgress;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingCommandPorts;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class SkillAdminSubcommandTest extends MockBukkitTestBase {

    private final RecordingCommandPorts.Skills skills = new RecordingCommandPorts.Skills();
    private CommandDispatcher<CommandSourceStack> dispatcher;
    private PlayerMock steve;
    private ConsoleCommandSenderMock console;

    @BeforeEach
    void setUp() {
        dispatcher = adventara(new SkillAdminSubcommand(skills, skills));
        steve = server.addPlayer("Steve");
        console = server.getConsoleSender();
    }

    @Test
    void show_ShouldListEverySkillWithLevelAndExperience() throws Exception {
        skills.progress = List.of(new SkillProgress(SkillType.MINING, 3, 5000, 20000));

        assertThat(run(dispatcher, "adventara admin skill steve", console)).isEqualTo(1);

        assertThat(messages(console)).containsExactly("Skills of Steve", " • Mining  Level 3  50 / 200 XP (25%)");
    }

    @Test
    void set_ShouldChangeTheLevelIgnoringCase() throws Exception {
        assertThat(run(dispatcher, "adventara admin skill Steve set mining 5", console)).isEqualTo(1);

        assertThat(skills.calls).containsExactly(
                new RecordingCommandPorts.Skills.Call(steve.getUniqueId(), SkillType.MINING, 5));
        assertThat(messages(console)).containsExactly("Set Mining of Steve to level 5.");
    }

    @Test
    void set_ShouldExplainUnknownSkillsPlayersAndMissingArguments() throws Exception {
        run(dispatcher, "adventara admin skill Steve set magic 5", console);
        run(dispatcher, "adventara admin skill Alex set MINING 5", console);
        run(dispatcher, "adventara admin skill Steve set", console);

        assertThat(skills.calls).isEmpty();
        assertThat(messages(console)).containsExactly(
                "Unknown skill magic. Use one of [MINING, WOODCUTTING, COMBAT, FARMING].",
                "Player Alex is not online.",
                "Usage: " + SkillAdminSubcommand.USAGE);
    }

    @Test
    void skill_ShouldSuggestSkillsAndRequireThePermission() {
        assertThat(suggestions(dispatcher, "adventara admin skill Steve set ", console))
                .containsExactlyInAnyOrder("MINING", "WOODCUTTING", "COMBAT", "FARMING");
        assertThat(accepts(dispatcher, "adventara admin skill Steve", steve)).isFalse();
        steve.addAttachment(plugin, "adventara.admin.skill", true);
        assertThat(accepts(dispatcher, "adventara admin skill Steve", steve)).isTrue();
    }
}
