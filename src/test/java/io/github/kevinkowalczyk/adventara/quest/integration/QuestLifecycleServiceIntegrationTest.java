package io.github.kevinkowalczyk.adventara.quest.integration;

import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.outbound.QuestStatusStore;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import java.util.Optional;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class})
public class QuestLifecycleServiceIntegrationTest {

    @Autowired
    private PlayerLoginUseCase logins;

    @Autowired
    EventBus eventBus;
    @Autowired
    QuestStatusQuery questStatuses;
    @Autowired
    QuestStatusStore questStatusStore;

    UUID player;

    @BeforeEach
    void setup() {
        player = UUID.randomUUID();
        PlayerLogins.login(logins, player);
    }

    @Test
    public void questReadyEvent_ShouldUpdateStatusToReady_WhenActive() {
        QuestId questId = QuestId.of("TestQuest-1");

        questStatusStore.put(player, questId, QuestStatus.ACTIVE);
        eventBus.post(new QuestReadyEvent(player, questId));

        assertEquals(Optional.of(QuestStatus.READY), questStatuses.statusOf(player, questId));
    }

    @Test
    public void questInteractionEvent_ShouldUpdateStatusToActive_WhenUnlocked() {
        QuestId questId = QuestId.of("TestQuest-1");

        questStatusStore.put(player, questId, QuestStatus.UNLOCKED);
        eventBus.post(new QuestInteractionEvent(player, questId));

        assertEquals(Optional.of(QuestStatus.ACTIVE), questStatuses.statusOf(player, questId));
    }

    @Test
    public void questInteractionEvent_ShouldUpdateStatusToCompleted_WhenReady() {
        QuestId questId = QuestId.of("TestQuest-1");

        questStatusStore.put(player, questId, QuestStatus.READY);
        eventBus.post(new QuestInteractionEvent(player, questId));

        assertEquals(Optional.of(QuestStatus.COMPLETED), questStatuses.statusOf(player, questId));
    }

    @Test
    public void questInteractionEvent_ShouldDoNothing_WhenLocked() {
        QuestId questId = QuestId.of("TestQuest-1");

        questStatusStore.put(player, questId, QuestStatus.LOCKED);
        eventBus.post(new QuestInteractionEvent(player, questId));

        assertEquals(Optional.of(QuestStatus.LOCKED), questStatuses.statusOf(player, questId));
    }

    @Test
    public void questInteractionEvent_ShouldDoNothing_WhenActive() {
        QuestId questId = QuestId.of("TestQuest-1");

        questStatusStore.put(player, questId, QuestStatus.ACTIVE);
        eventBus.post(new QuestInteractionEvent(player, questId));

        assertEquals(Optional.of(QuestStatus.ACTIVE), questStatuses.statusOf(player, questId));
    }

    @Test
    public void questInteractionEvent_ShouldUpdateStatusToCompleted_WhenReady_AndUnlockRequiredQuests() {
        QuestId questId = QuestId.of("TestQuest-1");
        QuestId dependentQuest = QuestId.of("TestQuest-2");

        questStatusStore.put(player, questId, QuestStatus.READY);
        eventBus.post(new QuestInteractionEvent(player, questId));

        assertEquals(Optional.of(QuestStatus.COMPLETED), questStatuses.statusOf(player, questId));
        assertEquals(Optional.of(QuestStatus.UNLOCKED), questStatuses.statusOf(player, dependentQuest));
    }

    @Test
    public void questInteractionEvent_ShouldNotUnlockRequiredQuests_WhenNotCompleted() {
        QuestId questName = QuestId.of("TestQuest-1");
        QuestId dependentQuest = QuestId.of("TestQuest-2");

        questStatusStore.put(player, questName, QuestStatus.ACTIVE);
        eventBus.post(new QuestInteractionEvent(player, questName));

        assertEquals(Optional.of(QuestStatus.ACTIVE), questStatuses.statusOf(player, questName));
        assertEquals(Optional.of(QuestStatus.LOCKED), questStatuses.statusOf(player, dependentQuest));
    }
}
