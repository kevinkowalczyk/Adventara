package de.htwsaar.stl.questplugin.quests.loader;

import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.quest.definition.loader.YamlQuestLoaderImpl;
import de.htwsaar.stl.questplugin.quest.definition.parser.QuestParser;
import de.htwsaar.stl.questplugin.quest.model.Quest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;


@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
class YamlQuestLoaderImplTest {

    @Autowired
    YamlQuestLoaderImpl loader;
    @Autowired
    QuestParser parser;

    @TempDir
    Path tempDir;

    @TempDir
    Path tempDir2;

    @BeforeEach
    void setUp() throws IOException {

        Files.writeString(tempDir.resolve("quest1.yml"), "name: Test Quest 1\nquestType: FARMING\n");
        Files.writeString(tempDir.resolve("quest2.yml"), "name: Test Quest 2\nquestType: FARMING\n");
        Files.writeString(tempDir.resolve("quest3.txt"), "name: Test Quest 3\nquestType: FARMING\n");
    }

    @Test
    void loadAllShouldOnlyLoadYamlQuestFiles() throws IOException {

        List<Quest> quests = loader.loadAll(tempDir);
        assertEquals(2, quests.size());

        List<String> namesOfQuests = quests.stream().map(Quest::getName).toList();
        assertTrue(namesOfQuests.contains("Test Quest 1"));
        assertTrue(namesOfQuests.contains("Test Quest 2"));

    }
    @Test
    void loadAllShouldReturnEmptyListWhenNoYmlFiles() throws IOException{

        Files.writeString(tempDir2.resolve("quest1.txt"), "name: Test Quest 1\nquestType: FARMING\n");
        Files.writeString(tempDir2.resolve("quest2.txt"), "name: Test Quest 2\nquestType: FARMING\n");
        Files.writeString(tempDir2.resolve("quest3.txt"), "name: Test Quest 3\nquestType: FARMING\n");

        List<Quest> quests = loader.loadAll(tempDir2);
        assertTrue(quests.isEmpty());

    }
}