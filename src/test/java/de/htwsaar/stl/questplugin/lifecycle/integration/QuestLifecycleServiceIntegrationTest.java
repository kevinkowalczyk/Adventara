package de.htwsaar.stl.questplugin.lifecycle.integration;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.questplugin.TestConfig;
import de.htwsaar.stl.questplugin.events.PlayerJoinedEvent;
import de.htwsaar.stl.questplugin.events.status.QuestInteractionEvent;
import de.htwsaar.stl.questplugin.events.status.QuestReadyEvent;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import de.htwsaar.stl.questplugin.status.service.QuestStatusService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class QuestLifecycleServiceIntegrationTest {

    @Autowired
    EventBus eventBus;
    @Autowired
    QuestStatusService questStatusService;

    UUID player;

    @BeforeEach
    void setup() {
        player = UUID.randomUUID();
        eventBus.post(new PlayerJoinedEvent(player));
    }

    @Test
    public void questReadyEvent_ShouldUpdateStatusToReady_WhenActive() {
        String questName = "TestQuest-1";

        questStatusService.updateStatus(player, questName, QuestStatus.ACTIVE);
        eventBus.post(new QuestReadyEvent(player, questName));

        assertEquals(QuestStatus.READY, questStatusService.getQuestStatus(player, questName));
    }

    @Test
    public void questInteractionEvent_ShouldUpdateStatusToActive_WhenUnlocked() {
        String questName = "TestQuest-1";

        questStatusService.updateStatus(player, questName, QuestStatus.UNLOCKED);
        eventBus.post(new QuestInteractionEvent(player, questName));

        assertEquals(QuestStatus.ACTIVE, questStatusService.getQuestStatus(player, questName));
    }

    @Test
    public void questInteractionEvent_ShouldUpdateStatusToCompleted_WhenReady() {
        String questName = "TestQuest-1";

        questStatusService.updateStatus(player, questName, QuestStatus.READY);
        eventBus.post(new QuestInteractionEvent(player, questName));

        assertEquals(QuestStatus.COMPLETED, questStatusService.getQuestStatus(player, questName));
    }

    @Test
    public void questInteractionEvent_ShouldDoNothing_WhenLocked() {
        String questName = "TestQuest-1";

        questStatusService.updateStatus(player, questName, QuestStatus.LOCKED);
        eventBus.post(new QuestInteractionEvent(player, questName));

        assertEquals(QuestStatus.LOCKED, questStatusService.getQuestStatus(player, questName));
    }

    @Test
    public void questInteractionEvent_ShouldDoNothing_WhenActive() {
        String questName = "TestQuest-1";

        questStatusService.updateStatus(player, questName, QuestStatus.ACTIVE);
        eventBus.post(new QuestInteractionEvent(player, questName));

        assertEquals(QuestStatus.ACTIVE, questStatusService.getQuestStatus(player, questName));
    }

    @Test
    public void questInteractionEvent_ShouldUpdateStatusToCompleted_WhenReady_AndUnlockRequiredQuests() {
        String questName = "TestQuest-1";
        String dependentQuest = "TestQuest-2";

        questStatusService.updateStatus(player, questName, QuestStatus.READY);
        eventBus.post(new QuestInteractionEvent(player, questName));

        assertEquals(QuestStatus.COMPLETED, questStatusService.getQuestStatus(player, questName));
        assertEquals(QuestStatus.UNLOCKED, questStatusService.getQuestStatus(player, dependentQuest));
    }

    @Test
    public void questInteractionEvent_ShouldNotUnlockRequiredQuests_WhenNotCompleted() {
        String questName = "TestQuest-1";
        String dependentQuest = "TestQuest-2";

        questStatusService.updateStatus(player, questName, QuestStatus.ACTIVE);
        eventBus.post(new QuestInteractionEvent(player, questName));

        assertEquals(QuestStatus.ACTIVE, questStatusService.getQuestStatus(player, questName));
        assertEquals(QuestStatus.LOCKED, questStatusService.getQuestStatus(player, dependentQuest));
    }
}