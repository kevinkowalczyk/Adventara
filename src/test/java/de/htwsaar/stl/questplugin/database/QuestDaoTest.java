package de.htwsaar.stl.questplugin.database;

import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.database.quest.list.QuestsDao;
import de.htwsaar.stl.questplugin.quests.model.Objective;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.model.enums.QuestTargetType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class QuestDaoTest {

    @Autowired
    QuestsDao questsDao;

    @Test
    void getQuests_shouldReturnAllQuestsInQuestsFolder() {
       Map<String, Quest> quests = questsDao.getQuests();

       assertTrue(quests.containsKey("TestQuest-1"));
       assertTrue(quests.containsKey("TestQuest-2"));
    }

    @Test
    void getQuest_shouldReturnQuestByName() {
        Optional<Quest> quest = questsDao.getQuest("TestQuest-1");

        assertTrue(quest.isPresent());
        assertEquals("TestQuest-1", quest.get().getName());
    }

    @Test
    void getQuest_shouldReturnEmptyOptional_whenThereIsNoQuest() {
        Optional<Quest> quest = questsDao.getQuest("NonExistentQuest");

        assertTrue(quest.isEmpty());
    }

    @Test
    void getRequirements_shouldReturnQuestRequirements() {
        Collection<String> requirements = questsDao.getRequirements("TestQuest-1");

        // TestQuest-1 doesn't have any requirements.
        assertTrue(requirements.isEmpty());


        Collection<String> requirements1 = questsDao.getRequirements("TestQuest-2");
        assertTrue(requirements1.contains("TestQuest-1"));
    }

    @Test
    void getObjectives_shouldReturnQuestObjectives() {
        Collection<Objective> objectives = questsDao.getObjectives("TestQuest-1");

        assertFalse(objectives.isEmpty());
        assertEquals(2, objectives.size());
        assertEquals(QuestTargetType.WOOD, objectives.stream().findFirst().get().getTarget());
    }
}