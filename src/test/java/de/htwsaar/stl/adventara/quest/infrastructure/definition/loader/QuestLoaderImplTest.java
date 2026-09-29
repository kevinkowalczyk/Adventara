package de.htwsaar.stl.adventara.quest.infrastructure.definition.loader;

import de.htwsaar.stl.adventara.quest.infrastructure.definition.config.QuestConfig;
import de.htwsaar.stl.adventara.quest.infrastructure.definition.parser.YamlQuestParserImpl;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

class QuestLoaderImplTest {

    private static final String LUMBERJACK_FILE = "A_Lumberjacks_Day.yml";
    private static final String TREELINE_FILE = "Creatures_at_the_Treeline.yml";

    @Test
    void loadAll_ShouldLoadTheRequestedQuestFiles() throws IOException {
        QuestLoader loader = new YamlQuestLoaderImpl(
                new YamlQuestParserImpl(), Path.of("src/main/resources/"));

        List<QuestConfig> quests = loader.loadAll(List.of(LUMBERJACK_FILE, TREELINE_FILE));

        assertThat(quests)
                .extracting(QuestConfig::getId)
                .containsExactly("a_lumberjacks_day", "creatures_at_the_treeline");
    }
}
