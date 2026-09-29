package de.htwsaar.stl.adventara.quest.domain.lifecycle.integration;

import com.google.common.eventbus.EventBus;
import de.htwsaar.stl.adventara.TestConfig;
import de.htwsaar.stl.adventara.playerdata.domain.events.PlayerJoinedEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestInteractionEvent;
import de.htwsaar.stl.adventara.quest.domain.events.status.QuestReadyEvent;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.domain.status.service.QuestStatusService;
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
        String questKey = "TestQuest-1";

        questStatusService.updateStatus(player, questKey, QuestStatus.ACTIVE);
        eventBus.post(new QuestReadyEvent(player, questKey));

        assertEquals(QuestStatus.READY, questStatusService.getQuestStatus(player, questKey));
    }

    @Test
    public void questInteractionEvent_ShouldUpdateStatusToActive_WhenUnlocked() {
        String questKey = "TestQuest-1";

        questStatusService.updateStatus(player, questKey, QuestStatus.UNLOCKED);
        eventBus.post(new QuestInteractionEvent(player, questKey));

        assertEquals(QuestStatus.ACTIVE, questStatusService.getQuestStatus(player, questKey));
    }

    @Test
    public void questInteractionEvent_ShouldUpdateStatusToCompleted_WhenReady() {
        String questKey = "TestQuest-1";

        questStatusService.updateStatus(player, questKey, QuestStatus.READY);
        eventBus.post(new QuestInteractionEvent(player, questKey));

        assertEquals(QuestStatus.COMPLETED, questStatusService.getQuestStatus(player, questKey));
    }

    @Test
    public void questInteractionEvent_ShouldDoNothing_WhenLocked() {
        String questKey = "TestQuest-1";

        questStatusService.updateStatus(player, questKey, QuestStatus.LOCKED);
        eventBus.post(new QuestInteractionEvent(player, questKey));

        assertEquals(QuestStatus.LOCKED, questStatusService.getQuestStatus(player, questKey));
    }

    @Test
    public void questInteractionEvent_ShouldDoNothing_WhenActive() {
        String questKey = "TestQuest-1";

        questStatusService.updateStatus(player, questKey, QuestStatus.ACTIVE);
        eventBus.post(new QuestInteractionEvent(player, questKey));

        assertEquals(QuestStatus.ACTIVE, questStatusService.getQuestStatus(player, questKey));
    }

    @Test
    public void questInteractionEvent_ShouldUpdateStatusToCompleted_WhenReady_AndUnlockRequiredQuests() {
        String questKey = "TestQuest-1";
        String dependentQuest = "TestQuest-2";

        questStatusService.updateStatus(player, questKey, QuestStatus.READY);
        eventBus.post(new QuestInteractionEvent(player, questKey));

        assertEquals(QuestStatus.COMPLETED, questStatusService.getQuestStatus(player, questKey));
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