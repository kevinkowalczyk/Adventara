package de.htwsaar.stl.questplugin.quests.loader;

import de.htwsaar.stl.questplugin.quest.definition.loader.QuestLoader;
import de.htwsaar.stl.questplugin.quest.definition.loader.YamlQuestLoaderImpl;
import de.htwsaar.stl.questplugin.quest.definition.parser.QuestParser;
import de.htwsaar.stl.questplugin.quest.definition.parser.YamlQuestParserImpl;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


class YamlQuestLoaderImplTest {

    private QuestParser questParser;

    private QuestLoader questLoader;

    private List<String> resourceNames = List.of("A_Lumberjacks_Day.yml", "Creatures_at_the_Treeline.yml");

    @BeforeEach
    void setUp() {
        questParser = new YamlQuestParserImpl();

        questLoader = new YamlQuestLoaderImpl(questParser, Path.of("src/main/resources/"));
    }

    @Test
    void loadAllShouldOnlyLoadYamlQuestFiles() throws IOException {
        // Assert
        List<Quest> expected = List.of(
                questParser.parse(stringToInputStream(
                        """
                                id: a_lumberjacks_day
                                name: A Lumberjack's Day
                                description: The sawmill always needs fresh timber. Spend a day gathering wood and clearing unwanted foliage.
                                questType: FARMING
                                deprecated: false
                                objectives:
                                  - key: fresh_timber
                                    title: Chop Fresh Timber
                                    target: WOOD
                                    amount: 28
                                  - key: dense-leaves
                                    title: Clear Dense Leaves
                                    target: LEAVES
                                    amount: 18
                                rewards:
                                  - name: MONEY
                                    amount: 12
                                  - name: SKILL_XP_WOODCUTTING
                                    amount: 60
                        """
                )),
                questParser.parse(stringToInputStream(
                        """
                                id: creatures_at_the_treeline
                                name: Creatures at the Treeline
                                description: Scouts report goblins and giant spiders gathering beyond the fields. Thin their numbers before they reach Ashwood.
                                questType: FIGHTING
                                deprecated: false
                                objectives:
                                  - key: goblin_kills
                                    title: Defeat Goblin Scouts
                                    target: GOBLIN
                                    amount: 8
                                  - key: spider_kills
                                    title: Clear the Giant Spiders
                                    target: SPIDER
                                    amount: 5
                                rewards:
                                  - name: MONEY
                                    amount: 18
                                  - name: SKILL_XP_COMBAT
                                    amount: 55
                                requirements:
                                  - type: QUEST
                                    quest: supplies_for_the_watch
                        """
                ))
        );

        // Act
        List<Quest> actual = questLoader.loadAll(resourceNames);

        // Assert
        assertThat(actual)
                .usingRecursiveFieldByFieldElementComparator()
                .isEqualTo(expected);
    }

    private InputStream stringToInputStream(String string) {
        return new ByteArrayInputStream(string.getBytes(StandardCharsets.UTF_8));
    }
}