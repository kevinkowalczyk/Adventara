package de.htwsaar.stl.questplugin.quests.parser;

import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.quests.exception.QuestParseException;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.model.enums.QuestType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class QuestParserTest {

    @Autowired
    QuestParser questParser;

    @AfterEach
    void tearDown() {
        questParser = null;
    }

    @Test
    void readingCorrectInputStream_ShouldReturnCorrectQuestObject() {
        InputStream is = this.getClass().getClassLoader().getResourceAsStream("quests/TestQuest-1.yml");
        Quest firstQuest = questParser.parse(is);

        assertEquals("TestQuest-1", firstQuest.getName());
        assertEquals("Sammle Blöcke!", firstQuest.getDescription());
        assertEquals(QuestType.FARMING, firstQuest.getQuestType());
    }

    @Test
    void readingNonExistentQuest_ShouldThrowQuestParseException() {
        InputStream is = this.getClass().getClassLoader().getResourceAsStream("quests/NonExistentQuest-999.yml");

        assertThrows(QuestParseException.class, () -> questParser.parse(is));
    }

    @Test
    void readingIncorrectSyntax_ShouldThrowQuestParseException() {
        InputStream is = this.getClass().getClassLoader().getResourceAsStream("TestIncorrectQuest-2.yml");

        assertThrows(QuestParseException.class, () -> questParser.parse(is));
    }
}