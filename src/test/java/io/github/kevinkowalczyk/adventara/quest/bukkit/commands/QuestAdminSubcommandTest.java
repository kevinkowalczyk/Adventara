package io.github.kevinkowalczyk.adventara.quest.bukkit.commands;

import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.accepts;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.adventara;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.messages;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.run;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.suggestions;
import static org.assertj.core.api.Assertions.assertThat;

import com.mojang.brigadier.CommandDispatcher;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.InMemoryQuestDefinitions;
import io.github.kevinkowalczyk.adventara.testsupport.RecordingCommandPorts;
import io.github.kevinkowalczyk.adventara.testsupport.TestPlatformTaskScheduler;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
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

    @Nested
    class ForceStatus {

        @Test
        void setsTheStatusOfAnotherPlayerIgnoringCase() throws Exception {
            // Act
            int result = run(dispatcher, "adventara admin quest steve timber ready", console);

            // Assert
            assertThat(result).isEqualTo(1);
            assertThat(administration.calls).containsExactly(new RecordingCommandPorts.QuestAdministration.Call(
                    steve.getUniqueId(), QuestId.of("timber"), QuestStatus.READY));
            assertThat(messages(console)).containsExactly("Set timber to READY for Steve.");
        }

        @Test
        void explainsUnknownQuestsStatusesPlayersAndMissingArguments() throws Exception {
            // Act
            run(dispatcher, "adventara admin quest Steve moon READY", console);
            run(dispatcher, "adventara admin quest Steve timber FINISHED", console);
            run(dispatcher, "adventara admin quest Alex timber READY", console);
            run(dispatcher, "adventara admin quest Steve", console);

            // Assert
            assertThat(administration.calls).isEmpty();
            assertThat(messages(console)).containsExactly(
                    "Unknown quest moon.",
                    "Unknown status FINISHED. Use one of [LOCKED, UNLOCKED, ACTIVE, COMPLETED, READY].",
                    "Player Alex is not online.",
                    "Usage: " + QuestAdminSubcommand.USAGE);
        }

        @Test
        void requiresTheAdminPermission() {
            // Act
            boolean withoutPermission = accepts(dispatcher, "adventara admin quest Steve timber READY", steve);

            // Assert
            assertThat(withoutPermission).isFalse();

            // Arrange
            steve.addAttachment(plugin, "adventara.admin.quest", true);

            // Act
            boolean withPermission = accepts(dispatcher, "adventara admin quest Steve timber READY", steve);

            // Assert
            assertThat(withPermission).isTrue();
        }
    }

    @Nested
    class Suggestions {

        @Test
        void offersPlayersQuestsAndStatuses() {
            // Act
            var players = suggestions(dispatcher, "adventara admin quest ", console);
            var quests = suggestions(dispatcher, "adventara admin quest Steve ", console);
            var statuses = suggestions(dispatcher, "adventara admin quest Steve timber re", console);

            // Assert
            assertThat(players).containsExactly("Steve");
            assertThat(quests).containsExactly("defend", "timber");
            assertThat(statuses).containsExactly("READY");
        }
    }

    private static Quest quest(String id) {
        return Quest.builder().id(QuestId.of(id)).name(id).build();
    }
}
