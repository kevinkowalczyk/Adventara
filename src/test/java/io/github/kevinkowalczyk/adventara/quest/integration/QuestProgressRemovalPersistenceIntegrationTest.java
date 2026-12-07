package io.github.kevinkowalczyk.adventara.quest.integration;

import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.playerdata.application.port.inbound.PlayerLoginUseCase;
import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusAdministration;
import io.github.kevinkowalczyk.adventara.quest.application.port.inbound.QuestStatusQuery;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.NpcInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.QuestDefinitionSynchronizer;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import io.github.kevinkowalczyk.testconfig.DaoIntegrationQuestTestConfig;
import java.util.Map;
import java.util.UUID;
import org.greenrobot.eventbus.EventBus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;

/**
 * Verifies that removing the progress of a ready quest cannot delete progress persisted later
 * for the same quest, using the real cache, save path and SQLite schema.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = {TestConfig.class, DaoIntegrationQuestTestConfig.class})
class QuestProgressRemovalPersistenceIntegrationTest {

    private static final String QUEST = DaoIntegrationQuestTestConfig.GATHER_TIMBER_QUEST_ID;
    private static final String OBJECTIVE = "oak_logs";
    private static final int REQUIRED = 12;

    @Autowired
    private PlayerLoginUseCase logins;

    @Autowired
    private EventBus eventBus;
    @Autowired
    private QuestStatusQuery statusQuery;
    @Autowired
    private QuestStatusAdministration statusAdministration;
    @Autowired
    private QuestProgressPersistenceService progressPersistence;
    @Autowired
    private QuestProgressDao progressDao;
    @Autowired
    private QuestDefinitionSynchronizer synchronizer;

    private UUID player;

    @BeforeEach
    void setUp() {
        // Other tests sharing this Spring context delete the quest definitions from the database.
        synchronizer.synchronize();

        player = UUID.randomUUID();
        PlayerLogins.login(logins, player);
        eventBus.post(new NpcInteractionEvent(player, QUEST, "miner"));
        eventBus.post(new QuestInteractionEvent(player, QUEST));
        assertThat(statusQuery.statusOf(player, QUEST)).contains(QuestStatus.ACTIVE);
    }

    @Test
    void save_ShouldDeletePersistedProgressOfAQuestThatBecameReady() {
        breakLogs(4);
        progressPersistence.savePlayer(player);
        assertThat(persistedProgress()).containsEntry(OBJECTIVE, 4);

        breakLogs(REQUIRED - 4);
        assertThat(statusQuery.statusOf(player, QUEST)).contains(QuestStatus.READY);
        assertThat(persistedProgress())
                .as("the database is only changed by the next save")
                .containsEntry(OBJECTIVE, 4);

        progressPersistence.savePlayer(player);

        assertThat(progressDao.getQuestProgress(player, QUEST)).isEmpty();
    }

    @Test
    void save_ShouldKeepProgressOfAQuestRestartedAfterItsRemoval() {
        breakLogs(4);
        progressPersistence.savePlayer(player);
        breakLogs(REQUIRED - 4);

        // The quest is reset and accepted again before the removal reached the database.
        statusAdministration.forceStatus(player, QUEST, QuestStatus.UNLOCKED);
        eventBus.post(new QuestInteractionEvent(player, QUEST));
        breakLogs(3);

        progressPersistence.savePlayer(player);
        progressPersistence.savePlayer(player);

        assertThat(persistedProgress()).containsEntry(OBJECTIVE, 3);
        assertThat(progressDao.getActiveQuestProgress(player))
                .as("the next login loads the restarted tracker")
                .containsKey(QUEST);
    }

    private Map<String, Integer> persistedProgress() {
        return progressDao.getQuestProgress(player, QUEST).map(QuestProgress::asMap).orElse(Map.of());
    }

    private void breakLogs(int amount) {
        for (int i = 0; i < amount; i++) {
            eventBus.post(new BlockBrokenEvent(player,
                    new BlockSource(BlockKey.minecraft("oak_log"), true, false)));
        }
    }
}
