package de.htwsaar.stl.questplugin.services;

import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.quests.service.QuestStatusService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class QuestStatusServiceTest {

    @Autowired
    QuestStatusService service;

    @Test
    public void testQuestStatusService() {

    }
}
