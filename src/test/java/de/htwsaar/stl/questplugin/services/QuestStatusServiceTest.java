package de.htwsaar.stl.questplugin.services;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.events.AcceptQuestEvent;
import de.htwsaar.stl.questplugin.events.ChangeQuestStatusEvent;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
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
        eventBus.post(new PlayerJoinedEvent(player));
    }

    @AfterEach
    void teardown() {
        player = null;
        service.empty();
    }

    @Test
    public void changeQuestStatus_shouldChangeQuestStatusAndUnlockQuest() {

        ChangeQuestStatusEvent changeQuestStatusEvent = new ChangeQuestStatusEvent(player, "TestQuest-1", QuestStatus.COMPLETED);

        service.changeQuestStatus(changeQuestStatusEvent);

        // Quest 1 should be completed
        assertSame(QuestStatus.COMPLETED, service.getQuestStatus(player, "TestQuest-1"));
        // Quest 2 has Quest 1 as requirement, as soon as Quest 1 is completed Quest 2 is unlocked
        assertSame(QuestStatus.UNLOCKED, service.getQuestStatus(player, "TestQuest-2"));
    }

    @Test
    public void changeQuestStatus_shouldChangeQuestStatusPerEventBus() {
        ChangeQuestStatusEvent changeQuestStatusEvent = new ChangeQuestStatusEvent(player, "TestQuest-2", QuestStatus.COMPLETED);

        eventBus.post(changeQuestStatusEvent);

        assertSame(QuestStatus.COMPLETED, service.getQuestStatus(player, "TestQuest-2"));
    }

    @Test
    public void acceptQuestTest_shouldAcceptQuest() {
        assertEquals(QuestStatus.UNLOCKED, service.getQuestStatus(player, "TestQuest-1"));

        eventBus.post(new AcceptQuestEvent(player, "TestQuest-1"));

        assertEquals(QuestStatus.ACTIVE, service.getQuestStatus(player, "TestQuest-1"));
    }

    @Test
    public void acceptQuestTest_shouldNotAcceptQuest() {
        assertEquals(QuestStatus.LOCKED, service.getQuestStatus(player, "TestQuest-2"));

        eventBus.post(new AcceptQuestEvent(player, "TestQuest-2"));

        assertEquals(QuestStatus.LOCKED, service.getQuestStatus(player, "TestQuest-2"));
    }

    @Test
    public void completeQuestTest_shouldCompleteQuest() {
        eventBus.post(new ChangeQuestStatusEvent(player, "TestQuest-1", QuestStatus.READY));

        assertEquals(QuestStatus.READY, service.getQuestStatus(player, "TestQuest-1"));

        eventBus.post(new AcceptQuestEvent(player, "TestQuest-1"));

        assertEquals(QuestStatus.COMPLETED, service.getQuestStatus(player, "TestQuest-1"));
    }

    @Test
    public void completeQuestTest_shouldNotCompleteQuest() {
        assertEquals(QuestStatus.LOCKED, service.getQuestStatus(player, "TestQuest-2"));

        eventBus.post(new AcceptQuestEvent(player, "TestQuest-2"));

        assertEquals(QuestStatus.LOCKED, service.getQuestStatus(player, "TestQuest-2"));
    }

    @Test
    public void playerJoinedTest_shouldAddAllQuestsForPlayer() {

        assertEquals(QuestStatus.UNLOCKED, service.getQuestStatus(player, "TestQuest-1"));
        assertEquals(QuestStatus.LOCKED, service.getQuestStatus(player, "TestQuest-2"));
    }

    @Test
    public void emptyTest_shouldDeleteAllEntries() {

        assertEquals(QuestStatus.UNLOCKED, service.getQuestStatus(player, "TestQuest-1"));

        service.empty();

        assertNull(service.getQuestStatus(player, "TestQuest-1"));
    }
}
