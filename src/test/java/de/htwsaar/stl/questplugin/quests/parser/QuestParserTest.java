package de.htwsaar.stl.questplugin.quests.parser;

import de.htwsaar.stl.questplugin.quests.exception.QuestParseException;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.model.enums.QuestType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

public class QuestParserTest {

    QuestParser questParser;

    @BeforeEach
    void setup() {
        questParser = new YamlQuestParserImpl();
    }

    @AfterEach
    void tearDown() {
        questParser = null;
    }

    @Test
    void readingCorrectInputStream_ShouldReturnCorrectQuestObject() {
        InputStream is = this.getClass().getClassLoader().getResourceAsStream("TestQuest-1.yml");
        Quest firstQuest = questParser.parse(is);

        assertEquals("TestQuest-1", firstQuest.getName());
        assertEquals("Sammle Blöcke!", firstQuest.getDescription());
        assertEquals(QuestType.FARMING, firstQuest.getQuestType());
    }

    @Test
    void readingNonExistentQuest_ShouldThrowQuestParseException() {
        InputStream is = this.getClass().getClassLoader().getResourceAsStream("NonExistentQuest-999.yml");

        assertThrows(QuestParseException.class, () -> questParser.parse(is));
    }

    @Test
    void readingIncorrectSyntax_ShouldThrowYamlException() {
        InputStream is = this.getClass().getClassLoader().getResourceAsStream("TestIncorrectQuest-2.yml");

        assertThrows(YAMLException.class, () -> questParser.parse(is));
    }
}