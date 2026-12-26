package io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.loader;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.config.QuestConfig;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.parser.YamlQuestParserImpl;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class QuestLoaderImplTest {

    private static final String LUMBERJACK_FILE = "A_Lumberjacks_Day.yml";
    private static final String TREELINE_FILE = "Creatures_at_the_Treeline.yml";

    @Test
    void loadAllLoadsTheRequestedQuestFiles() throws IOException {
        // Arrange
        QuestLoader loader = new YamlQuestLoaderImpl(
                new YamlQuestParserImpl(), Path.of("src/main/resources/"));

        // Act
        List<QuestConfig> quests = loader.loadAll(List.of(LUMBERJACK_FILE, TREELINE_FILE));

        // Assert
        assertThat(quests)
                .extracting(QuestConfig::getId)
                .containsExactly("a_lumberjacks_day", "creatures_at_the_treeline");
    }

    @Test
    void loadsNoQuestsWhenResourceNamesAreEmpty() throws IOException {
        // Arrange
        QuestLoader loader = new YamlQuestLoaderImpl(
                new YamlQuestParserImpl(), Path.of("src/main/resources/"));

        List<QuestConfig> quests = new ArrayList<>();

        // Act
        quests.addAll(loader.loadAll(List.of()));
        quests.addAll(loader.loadAll(null));

        // Assert
        assertThat(quests)
                .isEmpty();
    }
}
