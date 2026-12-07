package io.github.kevinkowalczyk.adventara.quest.integration;

import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.application.port.QuestStatusStore;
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
        String questKey = "TestQuest-1";

        questStatusStore.put(player, questKey, QuestStatus.ACTIVE);
        eventBus.post(new QuestReadyEvent(player, questKey));

        assertEquals(Optional.of(QuestStatus.READY), questStatuses.statusOf(player, questKey));
    }

    @Test
    public void questInteractionEvent_ShouldUpdateStatusToActive_WhenUnlocked() {
        String questKey = "TestQuest-1";

        questStatusStore.put(player, questKey, QuestStatus.UNLOCKED);
        eventBus.post(new QuestInteractionEvent(player, questKey));

        assertEquals(Optional.of(QuestStatus.ACTIVE), questStatuses.statusOf(player, questKey));
    }

    @Test
    public void questInteractionEvent_ShouldUpdateStatusToCompleted_WhenReady() {
        String questKey = "TestQuest-1";

        questStatusStore.put(player, questKey, QuestStatus.READY);
        eventBus.post(new QuestInteractionEvent(player, questKey));

        assertEquals(Optional.of(QuestStatus.COMPLETED), questStatuses.statusOf(player, questKey));
    }

    @Test
    public void questInteractionEvent_ShouldDoNothing_WhenLocked() {
        String questKey = "TestQuest-1";

        questStatusStore.put(player, questKey, QuestStatus.LOCKED);
        eventBus.post(new QuestInteractionEvent(player, questKey));

        assertEquals(Optional.of(QuestStatus.LOCKED), questStatuses.statusOf(player, questKey));
    }

    @Test
    public void questInteractionEvent_ShouldDoNothing_WhenActive() {
        String questKey = "TestQuest-1";

        questStatusStore.put(player, questKey, QuestStatus.ACTIVE);
        eventBus.post(new QuestInteractionEvent(player, questKey));

        assertEquals(Optional.of(QuestStatus.ACTIVE), questStatuses.statusOf(player, questKey));
    }

    @Test
    public void questInteractionEvent_ShouldUpdateStatusToCompleted_WhenReady_AndUnlockRequiredQuests() {
        String questKey = "TestQuest-1";
        String dependentQuest = "TestQuest-2";

        questStatusStore.put(player, questKey, QuestStatus.READY);
        eventBus.post(new QuestInteractionEvent(player, questKey));

        assertEquals(Optional.of(QuestStatus.COMPLETED), questStatuses.statusOf(player, questKey));
        assertEquals(Optional.of(QuestStatus.UNLOCKED), questStatuses.statusOf(player, dependentQuest));
    }

    @Test
    public void questInteractionEvent_ShouldNotUnlockRequiredQuests_WhenNotCompleted() {
        String questName = "TestQuest-1";
        String dependentQuest = "TestQuest-2";

        questStatusStore.put(player, questName, QuestStatus.ACTIVE);
        eventBus.post(new QuestInteractionEvent(player, questName));

        assertEquals(Optional.of(QuestStatus.ACTIVE), questStatuses.statusOf(player, questName));
        assertEquals(Optional.of(QuestStatus.LOCKED), questStatuses.statusOf(player, dependentQuest));
    }
}
