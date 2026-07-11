package de.htwsaar.stl.questplugin.quests.database;

import de.htwsaar.stl.questplugin.database.quest.list.QuestsDao;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class QuestDaoTest {

    @Autowired
    QuestsDao questsDao;

   @Test
    void getQuestsTest() {
       System.out.println(questsDao.getQuests());
    }
}