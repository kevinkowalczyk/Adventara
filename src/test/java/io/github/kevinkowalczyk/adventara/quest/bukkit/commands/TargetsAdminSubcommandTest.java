package io.github.kevinkowalczyk.adventara.quest.bukkit.commands;

import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.adventara;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.messages;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.run;
import static io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.CommandTestSupport.suggestions;
import static org.assertj.core.api.Assertions.assertThat;

import com.mojang.brigadier.CommandDispatcher;
import io.github.kevinkowalczyk.adventara.testsupport.TestQuestSourceCatalog;
import io.github.kevinkowalczyk.adventara.testsupport.mockbukkit.MockBukkitTestBase;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;

class TargetsAdminSubcommandTest extends MockBukkitTestBase {

    private CommandDispatcher<CommandSourceStack> dispatcher;
    private ConsoleCommandSenderMock console;

    @BeforeEach
    void setUp() {
        dispatcher = adventara(new TargetsAdminSubcommand(TestQuestSourceCatalog.vanilla()));
        console = server.getConsoleSender();
    }

    @Test
    void targets_ShouldFilterAndMarkBlockTags() throws Exception {
        assertThat(run(dispatcher, "adventara admin targets block log", console)).isEqualTo(1);

        assertThat(messages(console)).first().asString().startsWith("BLOCK_BREAK targets – page 1/");
        run(dispatcher, "adventara admin targets block logs", console);
        assertThat(messages(console)).contains(" • #minecraft:logs");
    }

    @Test
    void targets_ShouldPageTheFullListWithTheDashFilter() throws Exception {
        run(dispatcher, "adventara admin targets block", console);
        assertThat(messages(console)).last().asString().isEqualTo("Next page: /adventara admin targets block - 2");

        assertThat(run(dispatcher, "adventara admin targets block - 2", console)).isEqualTo(1);
        assertThat(messages(console)).first().asString().contains("page 2/");
    }

    @Test
    void targets_ShouldExplainEmptyResultsAndPagesOutOfRange() throws Exception {
        run(dispatcher, "adventara admin targets entity moon", console);
        run(dispatcher, "adventara admin targets structure - 99", console);

        assertThat(messages(console)).containsExactly("No entity targets match \"moon\".", "There is only 1 page.");
    }

    @Test
    void suggestions_ShouldOfferKindsAndMatchingKeys() {
        assertThat(suggestions(dispatcher, "adventara admin targets ", console))
                .containsExactly("block", "entity", "structure");
        assertThat(suggestions(dispatcher, "adventara admin targets entity zom", console))
                .contains("zombie");
    }
}
