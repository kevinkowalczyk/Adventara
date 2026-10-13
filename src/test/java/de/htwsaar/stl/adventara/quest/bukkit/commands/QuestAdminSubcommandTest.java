package de.htwsaar.stl.adventara.quest.bukkit.commands;

import static de.htwsaar.stl.adventara.testsupport.mockbukkit.CommandTestSupport.accepts;
import static de.htwsaar.stl.adventara.testsupport.mockbukkit.CommandTestSupport.adventara;
import static de.htwsaar.stl.adventara.testsupport.mockbukkit.CommandTestSupport.messages;
import static de.htwsaar.stl.adventara.testsupport.mockbukkit.CommandTestSupport.run;
import static de.htwsaar.stl.adventara.testsupport.mockbukkit.CommandTestSupport.suggestions;
import static org.assertj.core.api.Assertions.assertThat;

import com.mojang.brigadier.CommandDispatcher;
import de.htwsaar.stl.adventara.quest.domain.model.Quest;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.testsupport.InMemoryQuestDefinitions;
import de.htwsaar.stl.adventara.testsupport.RecordingCommandPorts;
import de.htwsaar.stl.adventara.testsupport.TestPlatformTaskScheduler;
import de.htwsaar.stl.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class QuestAdminSubcommandTest extends MockBukkitTestBase {

    private final RecordingCommandPorts.QuestAdministration administration =
            new RecordingCommandPorts.QuestAdministration();
    private CommandDispatcher<CommandSourceStack> dispatcher;
    private PlayerMock steve;
    private ConsoleCommandSenderMock console;

    @BeforeEach
    void setUp() {
        dispatcher = adventara(new QuestAdminSubcommand(administration,
                InMemoryQuestDefinitions.catalogOf(List.of(quest("timber"), quest("defend"))),
                new TestPlatformTaskScheduler()));
        steve = server.addPlayer("Steve");
        console = server.getConsoleSender();
    }

    @Test
    void forceStatus_ShouldSetTheStatusOfAnotherPlayerIgnoringCase() throws Exception {
        assertThat(run(dispatcher, "adventara admin quest steve timber ready", console)).isEqualTo(1);

        assertThat(administration.calls).containsExactly(new RecordingCommandPorts.QuestAdministration.Call(
                steve.getUniqueId(), "timber", QuestStatus.READY));
        assertThat(messages(console)).containsExactly("Set timber to READY for Steve.");
    }

    @Test
    void forceStatus_ShouldExplainUnknownQuestsStatusesPlayersAndMissingArguments() throws Exception {
        run(dispatcher, "adventara admin quest Steve moon READY", console);
        run(dispatcher, "adventara admin quest Steve timber FINISHED", console);
        run(dispatcher, "adventara admin quest Alex timber READY", console);
        run(dispatcher, "adventara admin quest Steve", console);

        assertThat(administration.calls).isEmpty();
        assertThat(messages(console)).containsExactly(
                "Unknown quest moon.",
                "Unknown status FINISHED. Use one of [LOCKED, UNLOCKED, ACTIVE, COMPLETED, READY].",
                "Player Alex is not online.",
                "Usage: " + QuestAdminSubcommand.USAGE);
    }

    @Test
    void suggestions_ShouldOfferPlayersQuestsAndStatuses() {
        assertThat(suggestions(dispatcher, "adventara admin quest ", console)).containsExactly("Steve");
        assertThat(suggestions(dispatcher, "adventara admin quest Steve ", console))
                .containsExactly("defend", "timber");
        assertThat(suggestions(dispatcher, "adventara admin quest Steve timber re", console))
                .containsExactly("READY");
    }

    @Test
    void forceStatus_ShouldBeUnavailableToPlayersWithoutPermission() {
        assertThat(accepts(dispatcher, "adventara admin quest Steve timber READY", steve)).isFalse();

        steve.addAttachment(plugin, "adventara.admin.quest", true);
        assertThat(accepts(dispatcher, "adventara admin quest Steve timber READY", steve)).isTrue();
    }

    private static Quest quest(String id) {
        return Quest.builder().id(id).name(id).build();
    }
}
