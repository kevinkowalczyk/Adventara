package de.htwsaar.stl.questplugin.database;

import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.database.quest.status.QuestStatusDao;
import de.htwsaar.stl.questplugin.database.quest.status.QuestStatusSqlRecord;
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

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class QuestStatusDaoTest {

    @Autowired
    QuestStatusDao questStatusDao;

    UUID player;
    UUID player2;
    Quest quest;
    Quest quest2;

    @BeforeEach
    void setup() {
        player = UUID.randomUUID();
        player2 = UUID.randomUUID();
        quest = new Quest();
        quest.setName("Test");
        quest.setQuestType(QuestType.FIGHTING);
        quest2 = new Quest();
        quest2.setName("Test2");
        quest2.setQuestType(QuestType.FARMING);
    }

    @AfterEach
    void teardown() {
        player = null;
        player2 = null;
        quest = null;
        quest2 = null;
        questStatusDao.clearAllQuestStatuses();
    }

    @Test
    void insertQuestStatus_shouldSaveQuestStatusInDatabase() {
        Collection<Quest> quests = List.of(quest, quest2);

        questStatusDao.insertQuestStatuses(player, quests);

        QuestStatus questStatus = questStatusDao.getQuestStatus(player, "Test");
        assertEquals(QuestStatus.LOCKED, questStatus);

        QuestStatus questStatus2 = questStatusDao.getQuestStatus(player, "Test2");
        assertEquals(QuestStatus.LOCKED, questStatus2);
    }

    @Test
    void setQuestStatusTest_shouldSetQuestStatusInDatabase() {
        Collection<Quest> quests = List.of(quest);

        questStatusDao.insertQuestStatuses(player, quests);

        questStatusDao.setQuestStatus(player, quest.getName(), QuestStatus.UNLOCKED);
        assertEquals(QuestStatus.UNLOCKED, questStatusDao.getQuestStatus(player, "Test"));

        questStatusDao.setQuestStatus(player, quest.getName(), QuestStatus.ACTIVE);
        assertEquals(QuestStatus.ACTIVE, questStatusDao.getQuestStatus(player, "Test"));

        questStatusDao.setQuestStatus(player, quest.getName(), QuestStatus.READY);
        assertEquals(QuestStatus.READY, questStatusDao.getQuestStatus(player, "Test"));

        questStatusDao.setQuestStatus(player, quest.getName(), QuestStatus.COMPLETED);
        assertEquals(QuestStatus.COMPLETED, questStatusDao.getQuestStatus(player, "Test"));
    }

    @Test
    void getQuestStatusesTest_shouldReturnAllQuestsOfPlayerWithStatus() {
        Collection<Quest> quests = List.of(quest, quest2);
        questStatusDao.insertQuestStatuses(player, quests);
        questStatusDao.insertQuestStatuses(player2, quests);

        Set<QuestStatusSqlRecord> statuses = questStatusDao.getQuestStatuses(player);
        assertEquals(2, statuses.size());
    }

    @Test
    void getQuestWithStatusesTest_shouldReturnAllQuestsWithCorrectStatus() {
        Collection<Quest> quests = List.of(quest, quest2);
        questStatusDao.insertQuestStatuses(player, quests);

        questStatusDao.setQuestStatus(player, quest.getName(), QuestStatus.UNLOCKED);

        Set<String> locked = questStatusDao.getQuestWithStatus(player, QuestStatus.LOCKED);

        assertTrue(locked.contains(quest2.getName()));
        assertFalse(locked.contains(quest.getName()));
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