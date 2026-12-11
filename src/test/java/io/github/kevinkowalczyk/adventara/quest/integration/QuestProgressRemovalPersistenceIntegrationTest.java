package io.github.kevinkowalczyk.adventara.quest.integration;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockKey;
import io.github.kevinkowalczyk.adventara.gameplay.domain.model.BlockSource;
import io.github.kevinkowalczyk.adventara.npc.domain.model.NpcId;
import io.github.kevinkowalczyk.adventara.quest.domain.events.progress.BlockBrokenEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.NpcInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.events.status.QuestInteractionEvent;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.PlayerLogins;
import io.github.kevinkowalczyk.adventara.testsupport.QuestDefinitionFixtures;
import io.github.kevinkowalczyk.adventara.testsupport.QuestServicesFixture;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/**
 * Verifies that removing the progress of a ready quest cannot delete progress persisted later
 * for the same quest, using the real cache, save path and SQLite schema, with no Spring.
 */
class QuestProgressRemovalPersistenceIntegrationTest {

    private static final QuestId QUEST = QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID;
    private static final ObjectiveKey OBJECTIVE = ObjectiveKey.of("oak_logs");
    private static final int REQUIRED = 12;

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final QuestServicesFixture quests = QuestServicesFixture.daoIntegrationQuests(database);
    private final UUID player = UUID.randomUUID();

    @Nested
    class Save {

        @Test
        void deletesThePersistedProgressOfAQuestThatBecameReady() {
            // Arrange
            acceptTheTimberQuest();
            breakLogs(4);
            savePlayer();
            assertThat(persistedProgress()).containsEntry(OBJECTIVE, 4);

            // Act
            breakLogs(REQUIRED - 4);
            assertThat(quests.statusQuery.statusOf(player, QUEST)).contains(QuestStatus.READY);
            assertThat(persistedProgress())
                    .as("the database is only changed by the next save")
                    .containsEntry(OBJECTIVE, 4);
            savePlayer();

            // Assert
            assertThat(quests.persistence.daos.questProgress.getQuestProgress(player, QUEST)).isEmpty();
        }

        @Test
        void keepsTheProgressOfAQuestRestartedAfterItsRemoval() {
            // Arrange
            acceptTheTimberQuest();
            breakLogs(4);
            savePlayer();
            breakLogs(REQUIRED - 4);

            // The quest is reset and accepted again before the removal reached the database.
            quests.statusAdministration.forceStatus(player, QUEST, QuestStatus.UNLOCKED);
            quests.eventBus.post(new QuestInteractionEvent(player, QUEST));
            breakLogs(3);

            // Act
            savePlayer();
            savePlayer();

            // Assert
            assertThat(persistedProgress()).containsEntry(OBJECTIVE, 3);
            assertThat(quests.persistence.daos.questProgress.getActiveQuestProgress(player).quests())
                    .as("the next login loads the restarted tracker")
                    .containsKey(QUEST);
        }
    }

    private void acceptTheTimberQuest() {
        PlayerLogins.login(quests.logins, player);
        quests.eventBus.post(new NpcInteractionEvent(player, QUEST, NpcId.of("miner")));
        quests.eventBus.post(new QuestInteractionEvent(player, QUEST));
        assertThat(quests.statusQuery.statusOf(player, QUEST)).contains(QuestStatus.ACTIVE);
    }

    /** Saves on the database thread, as the production callers do. */
    private void savePlayer() {
        quests.persistence.worker.call(() -> {
            quests.persistence.questLogs.savePlayer(player);
            return null;
        });
    }

    private Map<ObjectiveKey, Integer> persistedProgress() {
        return quests.persistence.daos.questProgress.getQuestProgress(player, QUEST)
                .map(QuestProgress::asMap)
                .orElse(Map.of());
    }

    private void breakLogs(int amount) {
        for (int i = 0; i < amount; i++) {
            quests.eventBus.post(new BlockBrokenEvent(player,
                    new BlockSource(BlockKey.minecraft("oak_log"), true, false)));
        }
    }
}
