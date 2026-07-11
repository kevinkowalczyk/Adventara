package de.htwsaar.stl.questplugin.database;

import de.htwsaar.stl.questplugin.database.quest.status.QuestStatusDao;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.model.enums.QuestType;
import de.htwsaar.stl.questplugin.quests.service.QuestStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class QuestStatusDaoTest {

    @Autowired
    QuestStatusDao questStatusDao;

    UUID player;
    Quest quest;

    @BeforeEach
    void setup() {
        player = UUID.randomUUID();
        quest = new Quest();
        quest.setName("Test");
        quest.setQuestType(QuestType.FIGHTING);
    }

    @AfterEach
    void teardown() {
        player = null;
        quest = null;
//        questStatusDao.clearAllQuestStatuses();
    }

    @Test
    void insertQuestStatus_shouldSaveQuestStatusInDatabase() {
        questStatusDao.insertQuestStatuses(player, List.of(quest));

        QuestStatus questStatus = questStatusDao.getQuestStatus(player, "Test");
        assertEquals(QuestStatus.LOCKED, questStatus);
    }

    @Test
    void getMissingQuestStatus_shouldReturnAllMissingQuestStatuses() {
        Set<String> currentQuests = Set.of("Test", "Test2", "Test3");

        questStatusDao.insertQuestStatuses(player, List.of(quest));

        Set<String> missingQuests = questStatusDao.getMissingQuestNames(player, currentQuests);

        assertFalse(missingQuests.contains("Test"));
        assertTrue(missingQuests.contains("Test2"));
        assertTrue(missingQuests.contains("Test3"));

    }
}