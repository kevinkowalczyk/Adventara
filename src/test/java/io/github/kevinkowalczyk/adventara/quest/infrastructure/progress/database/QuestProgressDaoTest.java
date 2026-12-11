package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.ProgressSnapshot;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.testsupport.QuestDefinitionFixtures;
import io.github.kevinkowalczyk.adventara.testsupport.QuestServicesFixture;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

/** DAO test on real SQLite with the village-story definitions synchronized, no Spring. See docs/testing.md. */
class QuestProgressDaoTest {

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final QuestServicesFixture quests = QuestServicesFixture.daoIntegrationQuests(database);
    private final QuestProgressDao questProgressDao = quests.persistence.daos.questProgress;

    @Nested
    class SaveQuestProgress {

        @Test
        void savesProgressWhenTheQuestDefinitionIsValid() {
            // Arrange
            UUID player = UUID.randomUUID();
            ProgressSnapshot snapshot = progressWithAmount(5).snapshot();

            // Act
            questProgressDao.saveQuestProgress(player, QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID, snapshot);

            // Assert
            assertThat(questProgressDao.getQuestProgress(player, QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID))
                    .as("saving valid quest progress should create row in database")
                    .isPresent();
        }

        @Test
        void doesNotSaveProgressOfADeprecatedQuestAndCreatesNoPlayerRow() {
            // Arrange
            UUID player = UUID.randomUUID();
            ProgressSnapshot snapshot = progressWithAmount(10).snapshot();

            // Act
            questProgressDao.saveQuestProgress(player, QuestDefinitionFixtures.RETIRED_ERRAND_QUEST_ID, snapshot);

            // Assert
            assertThat(database.count("players"))
                    .as("rejecting deprecated quest progress should not create an orphaned player row")
                    .isZero();
        }

        @Test
        void doesNotSaveProgressWithoutAQuestDefinitionAndCreatesNoPlayerRow() {
            // Arrange
            UUID player = UUID.randomUUID();
            QuestProgress progress = progressWithAmount(4);

            // Act
            questProgressDao.saveQuestProgress(player, QuestId.of("unknown-quest"), progress.snapshot());

            // Assert
            assertThat(questProgressDao.getQuestProgress(player, QuestId.of("unknown-quest")))
                    .as("progress without a matching quest definition must not be persisted")
                    .isEmpty();

            assertThat(database.count("players"))
                    .as("rejecting unknown quest progress should not create an orphaned player row")
                    .isZero();
        }
    }

    @Nested
    class GetActiveQuestProgress {

        @Test
        void doesNotLoadProgressOfADeprecatedQuest() {
            // Arrange
            UUID player = UUID.randomUUID();
            ProgressSnapshot snapshot = progressWithAmount(10).snapshot();
            questProgressDao.saveQuestProgress(player, QuestDefinitionFixtures.RETIRED_ERRAND_QUEST_ID, snapshot);

            // Act
            questProgressDao.getActiveQuestProgress(player);

            // Assert
            assertThat(questProgressDao.getQuestProgress(player, QuestDefinitionFixtures.RETIRED_ERRAND_QUEST_ID))
                    .as("progress shouldn't load when quest is deprecated")
                    .isEmpty();
        }
    }

    @Nested
    class RemoveProgress {

        @Test
        void deletesTheExistingProgressOfThePlayerAndQuest() {
            // Arrange
            UUID playerId = UUID.randomUUID();
            QuestId questId = QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID;
            questProgressDao.saveQuestProgress(playerId, questId, progressWithAmount(5).snapshot());

            // Act
            questProgressDao.removeProgress(playerId, questId);

            // Assert
            assertThat(questProgressDao.getQuestProgress(playerId, questId))
                    .as("removing progress should delete the matching database row")
                    .isEmpty();
        }

        @Test
        void ignoresAMissingPlayerOrQuestDefinition() {
            // Arrange
            UUID knownPlayerId = UUID.randomUUID();
            QuestId questId = QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID;
            questProgressDao.saveQuestProgress(knownPlayerId, questId, progressWithAmount(5).snapshot());

            // Act
            Throwable missingPlayerError = catchThrowable(
                    () -> questProgressDao.removeProgress(UUID.randomUUID(), questId));
            Throwable missingQuestError = catchThrowable(
                    () -> questProgressDao.removeProgress(knownPlayerId, QuestId.of("unknown_quest")));

            // Assert
            assertThat(missingPlayerError)
                    .as("a missing player should not cause a database deletion error")
                    .isNull();
            assertThat(missingQuestError)
                    .as("a missing quest definition should not cause a database deletion error")
                    .isNull();
            assertThat(questProgressDao.getQuestProgress(knownPlayerId, questId))
                    .as("invalid removal requests should leave existing progress intact")
                    .isPresent();
        }
    }

    @Nested
    class RemoveProgressExcept {

        @Test
        void deletesOnlyTheProgressOfQuestsNotKept()  {
            // Arrange
            UUID player = UUID.randomUUID();
            QuestId kept = QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID;
            QuestId removed = QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID;
            questProgressDao.saveQuestProgress(player, kept, progressWithAmount(5).snapshot());
            questProgressDao.saveQuestProgress(player, removed, progressWithAmount(5).snapshot());

            // Act
            questProgressDao.removeProgressExcept(player, Set.of(kept));

            // Assert
            assertThat(questProgressDao.getQuestProgress(player, kept))
                    .as("progress of a kept quest should stay in the database")
                    .isPresent();
            assertThat(questProgressDao.getQuestProgress(player, removed))
                    .as("progress of a quest that is not kept should be deleted")
                    .isEmpty();
        }

        @Test
        void deletesAllProgressOfThePlayerWhenNothingIsKept() {
            // Arrange
            UUID player = UUID.randomUUID();
            UUID otherPlayer = UUID.randomUUID();
            QuestId questId = QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID;
            questProgressDao.saveQuestProgress(player, questId, progressWithAmount(5).snapshot());
            questProgressDao.saveQuestProgress(otherPlayer, questId, progressWithAmount(2).snapshot());

            // Act
            questProgressDao.removeProgressExcept(player, Set.of());

            // Assert
            assertThat(questProgressDao.getQuestProgress(player, questId))
                    .as("an empty keep set should delete every row of the player")
                    .isEmpty();
            assertThat(questProgressDao.getQuestProgress(otherPlayer, questId))
                    .as("other players' progress must not be touched")
                    .isPresent();
        }

        @Test
        void ignoresAnUnknownPlayer() {
            // Arrange
            UUID knownPlayer = UUID.randomUUID();
            QuestId questId = QuestDefinitionFixtures.DEFEND_WATCH_QUEST_ID;
            questProgressDao.saveQuestProgress(knownPlayer, questId, progressWithAmount(5).snapshot());

            // Act
            Throwable error = catchThrowable(() -> questProgressDao.removeProgressExcept(UUID.randomUUID(), Set.of()));

            // Assert
            assertThat(error)
                    .as("an unknown player should not cause a database deletion error")
                    .isNull();
            assertThat(questProgressDao.getQuestProgress(knownPlayer, questId))
                    .as("the known player's progress must stay intact")
                    .isPresent();
        }
    }

    private QuestProgress progressWithAmount(int amount) {
        return new QuestProgress(
                Map.of(ObjectiveKey.of("collect_wheat"), amount),
                Map.of(ObjectiveKey.of("collect_wheat"), QuestProgressMileStone.NONE)
        );
    }
}
