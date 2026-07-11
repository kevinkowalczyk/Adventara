package de.htwsaar.stl.questplugin.quests.database;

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

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
    }

    @Test
    void insertQuestStatusTest() {
        Collection<Quest> quests = List.of(quest);

        questStatusDao.insertQuestStatuses(player, quests);

        QuestStatus questStatus = questStatusDao.getQuestStatus(player, "Test");
        assertEquals(QuestStatus.LOCKED, questStatus);
    }
}