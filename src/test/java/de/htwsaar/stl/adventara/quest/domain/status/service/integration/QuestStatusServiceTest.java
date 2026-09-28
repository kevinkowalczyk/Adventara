package de.htwsaar.stl.adventara.quest.domain.status.service.integration;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.TestConfig;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerJoinedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestInteractionEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;


@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
class QuestStatusServiceTest {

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
        service.empty();
        player = null;
    }

    @Test
    void playerShouldHaveInitialQuestStatuses() {

        assertEquals(QuestStatus.UNLOCKED, service.getQuestStatus(player, "TestQuest-1"));

        assertEquals(QuestStatus.LOCKED, service.getQuestStatus(player, "TestQuest-2"));
    }


    @Test
    void playerCanAcceptUnlockedQuest() {

        assertEquals(QuestStatus.UNLOCKED, service.getQuestStatus(player, "TestQuest-1"));

        eventBus.post(new QuestInteractionEvent(player, "TestQuest-1"));

        assertEquals(QuestStatus.ACTIVE, service.getQuestStatus(player, "TestQuest-1"));
    }


    @Test
    void playerCannotAcceptLockedQuest() {

        assertEquals(QuestStatus.LOCKED, service.getQuestStatus(player, "TestQuest-2"));

        eventBus.post(new QuestInteractionEvent(player, "TestQuest-2"));


        assertEquals(QuestStatus.LOCKED, service.getQuestStatus(player, "TestQuest-2"));
    }


    @Test
    void completedRequirementsShouldSetQuestReady() {

        // Accept quest first
        eventBus.post(new QuestInteractionEvent(player, "TestQuest-1"));

        assertEquals(QuestStatus.ACTIVE, service.getQuestStatus(player, "TestQuest-1"));

        // Progress finished
        eventBus.post(new QuestReadyEvent(player, "TestQuest-1"));

        assertEquals(QuestStatus.READY, service.getQuestStatus(player, "TestQuest-1"));
    }


    @Test
    void playerCanCompleteReadyQuest() {

        eventBus.post(new QuestInteractionEvent(player, "TestQuest-1"));

        eventBus.post(new QuestReadyEvent(player, "TestQuest-1"));

        // Click again to submit
        eventBus.post(new QuestInteractionEvent(player, "TestQuest-1"));

        assertEquals(QuestStatus.COMPLETED, service.getQuestStatus(player, "TestQuest-1"));
    }


    @Test
    void completingQuestUnlocksDependentQuests() {

        eventBus.post(new QuestInteractionEvent(player, "TestQuest-1"));

        eventBus.post(new QuestReadyEvent(player, "TestQuest-1"));

        eventBus.post(new QuestInteractionEvent(player, "TestQuest-1"));

        assertEquals(QuestStatus.COMPLETED, service.getQuestStatus(player, "TestQuest-1"));


        assertEquals(QuestStatus.UNLOCKED, service.getQuestStatus(player, "TestQuest-2"));
    }


    @Test
    void emptyShouldRemoveDatabaseAndCache() {

        assertEquals(QuestStatus.UNLOCKED, service.getQuestStatus(player, "TestQuest-1"));

        service.empty();

        assertNull(service.getQuestStatus(player, "TestQuest-1"));
    }
}