package io.github.kevinkowalczyk.adventara.quest.integration;

import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestReadyEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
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
class QuestStatusIntegrationTest {

    @Autowired
    private PlayerLoginUseCase logins;

    @Autowired
    QuestStatusQuery statuses;

    @Autowired
    EventBus eventBus;

    UUID player;

    @BeforeEach
    void setup() {
        player = UUID.randomUUID();
        PlayerLogins.login(logins, player);
    }

    @Test
    void playerShouldHaveInitialQuestStatuses() {

        assertEquals(Optional.of(QuestStatus.UNLOCKED), statuses.statusOf(player, QuestId.of("TestQuest-1")));

        assertEquals(Optional.of(QuestStatus.LOCKED), statuses.statusOf(player, QuestId.of("TestQuest-2")));
    }

    @Test
    void playerCanAcceptUnlockedQuest() {

        assertEquals(Optional.of(QuestStatus.UNLOCKED), statuses.statusOf(player, QuestId.of("TestQuest-1")));

        eventBus.post(new QuestInteractionEvent(player, QuestId.of("TestQuest-1")));

        assertEquals(Optional.of(QuestStatus.ACTIVE), statuses.statusOf(player, QuestId.of("TestQuest-1")));
    }

    @Test
    void playerCannotAcceptLockedQuest() {

        assertEquals(Optional.of(QuestStatus.LOCKED), statuses.statusOf(player, QuestId.of("TestQuest-2")));

        eventBus.post(new QuestInteractionEvent(player, QuestId.of("TestQuest-2")));

        assertEquals(Optional.of(QuestStatus.LOCKED), statuses.statusOf(player, QuestId.of("TestQuest-2")));
    }

    @Test
    void completedRequirementsShouldSetQuestReady() {

        // Accept quest first
        eventBus.post(new QuestInteractionEvent(player, QuestId.of("TestQuest-1")));

        assertEquals(Optional.of(QuestStatus.ACTIVE), statuses.statusOf(player, QuestId.of("TestQuest-1")));

        // Progress finished
        eventBus.post(new QuestReadyEvent(player, QuestId.of("TestQuest-1")));

        assertEquals(Optional.of(QuestStatus.READY), statuses.statusOf(player, QuestId.of("TestQuest-1")));
    }

    @Test
    void playerCanCompleteReadyQuest() {

        eventBus.post(new QuestInteractionEvent(player, QuestId.of("TestQuest-1")));

        eventBus.post(new QuestReadyEvent(player, QuestId.of("TestQuest-1")));

        // Click again to submit
        eventBus.post(new QuestInteractionEvent(player, QuestId.of("TestQuest-1")));

        assertEquals(Optional.of(QuestStatus.COMPLETED), statuses.statusOf(player, QuestId.of("TestQuest-1")));
    }

    @Test
    void completingQuestUnlocksDependentQuests() {

        eventBus.post(new QuestInteractionEvent(player, QuestId.of("TestQuest-1")));

        eventBus.post(new QuestReadyEvent(player, QuestId.of("TestQuest-1")));

        eventBus.post(new QuestInteractionEvent(player, QuestId.of("TestQuest-1")));

        assertEquals(Optional.of(QuestStatus.COMPLETED), statuses.statusOf(player, QuestId.of("TestQuest-1")));

        assertEquals(Optional.of(QuestStatus.UNLOCKED), statuses.statusOf(player, QuestId.of("TestQuest-2")));
    }
}
