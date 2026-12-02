package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.TestConfig;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.ProgressSnapshot;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.definition.QuestDefinitionSynchronizer;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseIntegrationTest;
import io.github.kevinkowalczyk.testconfig.DaoIntegrationQuestTestConfig;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;

@ContextConfiguration(classes = {
        TestConfig.class,
        DaoIntegrationQuestTestConfig.class
})
class QuestProgressDaoTest extends DatabaseIntegrationTest {

    @Autowired
    QuestProgressDao questProgressDao;

    @Autowired
    QuestDefinitionSynchronizer synchronizer;

    @BeforeEach
    void setup() {
        // Database integration test cleans quest_definitions after every run
        synchronizer.synchronize();
    }

    @Test
    void shouldSaveProgress_WhenQuestDefinition_IsValid() {
        // Arrange
        UUID player = UUID.randomUUID();
        ProgressSnapshot snapshot = progressWithAmount(5).snapshot();

        // Act
        questProgressDao.saveQuestProgress(player, DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID, snapshot);

        // Assert
        assertThat(questProgressDao.getQuestProgress(player, DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID))
                .as("saving valid quest progress should create row in database")
                .isPresent();
    }

    @Test
    void shouldNotSaveProgress_WhenQuestDefinition_IsDeprecated() {
        // Arrange
        UUID player = UUID.randomUUID();
        ProgressSnapshot snapshot = progressWithAmount(10).snapshot();

        // Act
        questProgressDao.saveQuestProgress(player, DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID, snapshot);

        // Assert
        assertThat(dsl.fetchCount(dsl.selectFrom("players")))
                .as("rejecting deprecated quest progress should not create an orphaned player row")
                .isZero();
    }

    @Test
    void shouldNotLoadProgress_WhenQuestDefinition_IsDeprecated() {
        // Arrange
        UUID player = UUID.randomUUID();
        ProgressSnapshot snapshot = progressWithAmount(10).snapshot();

        questProgressDao.saveQuestProgress(player, DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID, snapshot);

        // Act
        questProgressDao.getActiveQuestProgress(player);

        // Assert
        assertThat(questProgressDao.getQuestProgress(player, DaoIntegrationQuestTestConfig.RETIRED_ERRAND_QUEST_ID))
                .as("progress shouldn't load when quest is deprecated")
                .isEmpty();
    }

    @Test
    void savingQuestProgress_WhenQuestDefinitionIsMissing_ShouldNotCreateData() {
        // Arrange
        UUID player = UUID.randomUUID();
        QuestProgress progress = progressWithAmount(4);

        // Act
        questProgressDao.saveQuestProgress(player, "unknown-quest", progress.snapshot());

        // Assert
        assertThat(questProgressDao.getQuestProgress(player, "unknown-quest"))
                .as("progress without a matching quest definition must not be persisted")
                .isEmpty();

        assertThat(dsl.fetchCount(dsl.selectFrom("players")))
                .as("rejecting unknown quest progress should not create an orphaned player row")
                .isZero();
    }

    @Test
    void removeProgress_ShouldDeleteExistingPlayerQuestProgress() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        String questKey = DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID;
        questProgressDao.saveQuestProgress(playerId, questKey, progressWithAmount(5).snapshot());

        // Act
        questProgressDao.removeProgress(playerId, questKey);

        // Assert
        assertThat(questProgressDao.getQuestProgress(playerId, questKey))
                .as("removing progress should delete the matching database row")
                .isEmpty();
    }

    @Test
    void removeProgress_ShouldIgnoreMissingPlayerOrQuestDefinition() {
        // Arrange
        UUID knownPlayerId = UUID.randomUUID();
        String questKey = DaoIntegrationQuestTestConfig.DEFEND_WATCH_QUEST_ID;
        questProgressDao.saveQuestProgress(knownPlayerId, questKey, progressWithAmount(5).snapshot());

        // Act
        Throwable missingPlayerError = catchThrowable(
                () -> questProgressDao.removeProgress(UUID.randomUUID(), questKey));
        Throwable missingQuestError = catchThrowable(
                () -> questProgressDao.removeProgress(knownPlayerId, "unknown_quest"));

        // Assert
        assertThat(missingPlayerError)
                .as("a missing player should not cause a database deletion error")
                .isNull();
        assertThat(missingQuestError)
                .as("a missing quest definition should not cause a database deletion error")
                .isNull();
        assertThat(questProgressDao.getQuestProgress(knownPlayerId, questKey))
                .as("invalid removal requests should leave existing progress intact")
                .isPresent();
    }

    private QuestProgress progressWithAmount(int amount) {
        return new QuestProgress(
                Map.of("collect_wheat", amount),
                Map.of("collect_wheat", QuestProgressMileStone.NONE)
        );
    }
}
