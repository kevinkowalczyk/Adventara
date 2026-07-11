package de.htwsaar.stl.questplugin.services;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.quests.model.Quest;
import de.htwsaar.stl.questplugin.quests.model.enums.QuestType;
import de.htwsaar.stl.questplugin.quests.service.QuestStatus;
import de.htwsaar.stl.questplugin.quests.service.QuestStatusService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import static org.junit.jupiter.api.Assertions.*;

import java.util.UUID;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class QuestStatusServiceTest {

    @Autowired
    QuestStatusService service;
    @Autowired
    EventBus eventBus;

    UUID player;

    @BeforeEach
    void setup() {
        player = UUID.randomUUID();
    }

    @AfterEach
    void teardown() {
        player = null;
        service.empty();
    }

    @Test
    public void testQuestStatusService() {

    }

    @Test
    public void playerJoinedTest_shouldAddAllQuestsForPlayer() {
        eventBus.post(new PlayerJoinedEvent(player));

        assertEquals(QuestStatus.UNLOCKED, service.getQuestStatus(player, "TestQuest-1"));
        assertEquals(QuestStatus.LOCKED, service.getQuestStatus(player, "TestQuest-2"));
    }

    @Test
    public void emptyTest_shouldDeleteAllEntries() {
        eventBus.post(new PlayerJoinedEvent(player));

        assertEquals(QuestStatus.UNLOCKED, service.getQuestStatus(player, "TestQuest-1"));

        service.empty();

        assertNull(service.getQuestStatus(player, "TestQuest-1"));
    }
}
