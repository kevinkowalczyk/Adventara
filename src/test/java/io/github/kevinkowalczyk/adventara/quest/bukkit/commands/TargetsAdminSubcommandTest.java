package io.github.kevinkowalczyk.adventara.quest.bukkit.commands;

import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.adventara;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.messages;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.run;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.suggestions;
import static org.assertj.core.api.Assertions.assertThat;

import com.mojang.brigadier.CommandDispatcher;
import io.github.kevinkowalczyk.adventara.testsupport.TestGameplaySourceCatalog;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;

class TargetsAdminSubcommandTest extends MockBukkitTestBase {

    private CommandDispatcher<CommandSourceStack> dispatcher;
    private ConsoleCommandSenderMock console;

    @BeforeEach
    void setUp() {
        dispatcher = adventara(new TargetsAdminSubcommand(TestGameplaySourceCatalog.vanilla()));
        console = server.getConsoleSender();
    }

    @Nested
    class Targets {

        @Test
        void filtersAndMarksBlockTags() throws Exception {
            // Act
            int result = run(dispatcher, "adventara admin targets block log", console);

            // Assert
            assertThat(result).isEqualTo(1);
            assertThat(messages(console)).first().asString().startsWith("BLOCK_BREAK targets – page 1/");

            // Act
            run(dispatcher, "adventara admin targets block logs", console);

            // Assert
            assertThat(messages(console)).contains(" • #minecraft:logs");
        }

        @Test
        void pagesTheFullListWithTheDashFilter() throws Exception {
            // Act
            run(dispatcher, "adventara admin targets block", console);

            // Assert
            assertThat(messages(console)).last().asString().isEqualTo("Next page: /adventara admin targets block - 2");

            // Act
            int result = run(dispatcher, "adventara admin targets block - 2", console);

            // Assert
            assertThat(result).isEqualTo(1);
            assertThat(messages(console)).first().asString().contains("page 2/");
        }

        @Test
        void explainsEmptyResultsAndPagesOutOfRange() throws Exception {
            // Act
            run(dispatcher, "adventara admin targets entity moon", console);
            run(dispatcher, "adventara admin targets structure - 99", console);

            // Assert
            assertThat(messages(console)).containsExactly("No entity targets match \"moon\".", "There is only 1 page.");
        }
    }

    @Nested
    class Suggestions {

        @Test
        void offersKindsAndMatchingKeys() {
            // Act
            var kinds = suggestions(dispatcher, "adventara admin targets ", console);
            var zombies = suggestions(dispatcher, "adventara admin targets entity zom", console);

            // Assert
            assertThat(kinds).containsExactly("block", "entity", "structure");
            assertThat(zombies).contains("zombie");
        }
    }
}
