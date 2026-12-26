package io.github.kevinkowalczyk.adventara.quest.infrastructure.log.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.enums.RewardType;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.log.RewardClaimState;
import io.github.kevinkowalczyk.adventara.quest.domain.model.BuiltInReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.ItemReward;
import io.github.kevinkowalczyk.adventara.quest.domain.model.Quest;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.claim.database.RewardClaimDao;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.log.cache.QuestLogCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.QuestStatusDao;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseTransactions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import io.github.kevinkowalczyk.adventara.testsupport.QuestDefinitionFixtures;
import io.github.kevinkowalczyk.adventara.testsupport.QuestServicesFixture;
import io.github.kevinkowalczyk.adventara.testsupport.TestDaos;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

class QuestLogPersistenceServiceTest {

    private static final QuestId ACTIVE_QUEST = QuestId.of("gather_timber");
    private static final QuestId FINISHED_QUEST = QuestId.of("build_barricade");
    private static final ObjectiveKey OBJECTIVE = ObjectiveKey.of("oak_logs");

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    private final DatabaseWorker worker = DatabaseWorkers.inline();
    private final UUID player = UUID.randomUUID();
    private QuestLogCache cache;
    private QuestStatusDao statusDao;
    private QuestProgressDao progressDao;
    private RewardClaimDao claimDao;
    private QuestLogPersistenceService persistence;

    @BeforeEach
    void setup() {
        cache = new QuestLogCache(new PlayerDataCache());
        statusDao = mock(QuestStatusDao.class);
        progressDao = mock(QuestProgressDao.class);
        claimDao = mock(RewardClaimDao.class);
        persistence = new QuestLogPersistenceService(
                cache, statusDao, progressDao, claimDao, new DatabaseTransactions(database.dsl(), worker), worker);
    }

    @Nested
    class LoadPlayer {

        @Test
        void restoresProgressOnlyForQuestsThatAreActive() {
            // Arrange
            when(statusDao.getPlayerStatuses(player)).thenReturn(new PlayerQuestStatuses(player, Map.of(
                    ACTIVE_QUEST, QuestStatus.ACTIVE,
                    FINISHED_QUEST, QuestStatus.READY)));
            when(progressDao.getActiveQuestProgress(player)).thenReturn(new PlayerQuestProgress(player, Map.of(
                    ACTIVE_QUEST, progress(3),
                    FINISHED_QUEST, progress(5))));

            // Act
            persistence.prepareLoad(player).join().apply();

            // Assert
            assertThat(cache.find(player).orElseThrow().progressSnapshot().quests())
                    .as("only the active quest keeps its stored progress")
                    .containsOnlyKeys(ACTIVE_QUEST);
            assertThat(cache.find(player).orElseThrow().amountOf(ACTIVE_QUEST, OBJECTIVE)).isEqualTo(3);
            assertThat(cache.find(player).orElseThrow().statusOf(FINISHED_QUEST)).contains(QuestStatus.READY);
        }

        @Test
        void startsAnActiveQuestWithoutStoredProgressFromZero() {
            // Arrange
            when(statusDao.getPlayerStatuses(player)).thenReturn(new PlayerQuestStatuses(player, Map.of(
                    ACTIVE_QUEST, QuestStatus.ACTIVE)));
            when(progressDao.getActiveQuestProgress(player)).thenReturn(PlayerQuestProgress.empty(player));

            // Act
            persistence.prepareLoad(player).join().apply();

            // Assert
            assertThat(cache.find(player).orElseThrow().progressSnapshot().quests())
                    .containsOnlyKeys(ACTIVE_QUEST);
            assertThat(cache.find(player).orElseThrow().amountOf(ACTIVE_QUEST, OBJECTIVE)).isZero();
        }
    }

    @Nested
    class SavePlayer {

        @Test
        void writesStatusesThenDeletesProgressOfNonActiveQuestsThenWritesActiveProgress() {
            // Arrange
            cacheLog(Map.of(ACTIVE_QUEST, QuestStatus.ACTIVE, FINISHED_QUEST, QuestStatus.READY),
                    Map.of(ACTIVE_QUEST, progress(4)));

            // Act
            saveOnDatabaseThread(persistence);

            // Assert
            var order = inOrder(statusDao, progressDao);
            order.verify(statusDao).savePlayer(new PlayerQuestStatuses(player, Map.of(
                    ACTIVE_QUEST, QuestStatus.ACTIVE,
                    FINISHED_QUEST, QuestStatus.READY)));
            order.verify(progressDao).removeProgressExcept(player, Set.of(ACTIVE_QUEST));
            order.verify(progressDao).saveQuestProgress(eq(player), eq(ACTIVE_QUEST), eq(progress(4).snapshot()));
            verify(progressDao, never()).saveQuestProgress(eq(player), eq(FINISHED_QUEST), any());
        }

        @Test
        void deletesEveryStoredRowWhenNoQuestIsActive() {
            // Arrange
            cacheLog(Map.of(FINISHED_QUEST, QuestStatus.READY), Map.of());

            // Act
            saveOnDatabaseThread(persistence);

            // Assert
            verify(progressDao).removeProgressExcept(player, Set.of());
            verify(progressDao, never()).saveQuestProgress(any(), any(), any());
        }

        @Test
        void leavesThePersistedDataOfAPlayerWithoutCachedLogUntouched() {
            // Act
            saveOnDatabaseThread(persistence);

            // Assert
            verifyNoInteractions(statusDao, progressDao, claimDao);
        }

        @Test
        void propagatesDatabaseFailure() {
            // Arrange
            cacheLog(Map.of(ACTIVE_QUEST, QuestStatus.ACTIVE), Map.of(ACTIVE_QUEST, progress(4)));
            DataAccessException failure = new DataAccessException("database unavailable");
            doThrow(failure).when(statusDao).savePlayer(any());

            // Act & Assert
            assertThatThrownBy(() -> saveOnDatabaseThread(persistence)).isSameAs(failure);
        }
    }

    @Nested
    class SaveIsAtomic {

        @Test
        void keepsTheStoredStatusesAndProgressWhenAProgressWriteFails() {
            // Arrange
            QuestServicesFixture quests = QuestServicesFixture.daoIntegrationQuests(database);
            QuestStatusDao storedStatuses = quests.persistence.daos.questStatuses;
            QuestProgressDao storedProgress = quests.persistence.daos.questProgress;
            QuestId gather = QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID;
            QuestId barricade = QuestDefinitionFixtures.DELIVER_BARRICADE_SUPPLIES_QUEST_ID;

            storedStatuses.insertInitial(player, Set.of(gather, barricade));
            QuestLogPersistenceService stored = new QuestLogPersistenceService(
                    cache, storedStatuses, storedProgress, claimDao, new DatabaseTransactions(database.dsl(), worker), worker);
            cacheLog(Map.of(gather, QuestStatus.ACTIVE, barricade, QuestStatus.ACTIVE),
                    Map.of(gather, progress(4), barricade, progress(7)));
            saveOnDatabaseThread(stored);

            // The next save changes statuses and deletes progress before its first progress write fails.
            DataAccessException failure = new DataAccessException("progress write failed");
            QuestProgressDao failingProgress = spy(storedProgress);
            doThrow(failure).when(failingProgress).saveQuestProgress(any(), any(), any());
            QuestLogPersistenceService failing = new QuestLogPersistenceService(
                    cache, storedStatuses, failingProgress, claimDao, new DatabaseTransactions(database.dsl(), worker), worker);
            cacheLog(Map.of(gather, QuestStatus.ACTIVE, barricade, QuestStatus.READY),
                    Map.of(gather, progress(9)));

            // Act
            Throwable thrown = catchThrowable(() -> saveOnDatabaseThread(failing));

            // Assert
            assertThat(thrown)
                    .as("the failure is still reported as it was before the transaction")
                    .isSameAs(failure);
            assertThat(storedStatuses.getPlayerStatuses(player).statuses())
                    .as("the status change is rolled back")
                    .isEqualTo(Map.of(gather, QuestStatus.ACTIVE, barricade, QuestStatus.ACTIVE));
            assertThat(storedProgress.getActiveQuestProgress(player).quests())
                    .as("the deleted progress is restored")
                    .containsOnlyKeys(gather, barricade);
            assertThat(storedProgress.getActiveQuestProgress(player).quests().get(gather).snapshot())
                    .as("the progress of the first quest keeps its stored amount")
                    .isEqualTo(progress(4).snapshot());
        }
    }

    @Nested
    class RewardClaims {

        private final QuestServicesFixture quests = QuestServicesFixture.daoIntegrationQuests(database);
        private final TestDaos daos = quests.persistence.daos;
        private final Quest quest = Quest.builder()
                .id(QuestDefinitionFixtures.GATHER_TIMBER_QUEST_ID)
                .rewards(List.of(new ItemReward("bread", 3), new BuiltInReward(RewardType.MONEY, 5)))
                .build();

        @Test
        void areStoredAndLoadedTogetherWithTheCompletedStatus() {
            // Arrange
            daos.questStatuses.insertInitial(player, Set.of(quest.id()));
            QuestLogPersistenceService stored = storedWith(daos.rewardClaims);
            QuestLog log = completedLog();

            // Act
            saveOnDatabaseThread(stored);
            cache.remove(player);
            stored.prepareLoad(player).join().apply();

            // Assert
            QuestLog loaded = cache.find(player).orElseThrow();
            assertThat(loaded.statusOf(quest.id())).contains(QuestStatus.COMPLETED);
            assertThat(loaded.rewardClaims()).containsExactlyInAnyOrderElementsOf(log.rewardClaims());
        }

        @Test
        void rollBackTheCompletedStatusWhenTheyCannotBeStored() {
            // Arrange
            daos.questStatuses.insertInitial(player, Set.of(quest.id()));
            DataAccessException failure = new DataAccessException("claim write failed");
            doThrow(failure).when(claimDao).replaceClaims(any(), any());
            completedLog();

            // Act
            Throwable thrown = catchThrowable(() -> saveOnDatabaseThread(storedWith(claimDao)));

            // Assert
            assertThat(thrown).isSameAs(failure);
            assertThat(daos.questStatuses.getPlayerStatuses(player).statusOf(quest.id()))
                    .contains(QuestStatus.LOCKED);
        }

        @Test
        void loadAnInterruptedDeliveryAsUncertain() {
            // Arrange
            QuestLogPersistenceService stored = storedWith(daos.rewardClaims);
            QuestLog log = completedLog();
            log.rewardClaims().forEach(claim -> log.beginDelivery(claim.id()));
            saveOnDatabaseThread(stored);

            // Act
            stored.prepareLoad(player).join().apply();

            // Assert
            assertThat(cache.find(player).orElseThrow().rewardClaims()).hasSize(2)
                    .allSatisfy(claim -> assertThat(claim.state()).isEqualTo(RewardClaimState.UNCERTAIN));
        }

        private QuestLogPersistenceService storedWith(RewardClaimDao claims) {
            return new QuestLogPersistenceService(cache, daos.questStatuses, daos.questProgress, claims,
                    new DatabaseTransactions(database.dsl(), worker), worker);
        }

        private QuestLog completedLog() {
            cacheLog(Map.of(quest.id(), QuestStatus.READY), Map.of());
            QuestLog log = cache.find(player).orElseThrow();
            log.complete(quest, Instant.parse("2026-01-02T03:04:05Z"));
            return log;
        }
    }

    @Nested
    class SaveAll {

        @Test
        void attemptsRemainingPlayersAndReportsFailuresAfterwards() {
            // Arrange
            UUID failingPlayer = UUID.randomUUID();
            UUID successfulPlayer = UUID.randomUUID();
            cacheLogFor(failingPlayer, Map.of(ACTIVE_QUEST, QuestStatus.ACTIVE), Map.of(ACTIVE_QUEST, progress(4)));
            cacheLogFor(successfulPlayer, Map.of(ACTIVE_QUEST, QuestStatus.ACTIVE), Map.of(ACTIVE_QUEST, progress(2)));
            DataAccessException failure = new DataAccessException("progress save failed");
            doThrow(failure).when(progressDao).saveQuestProgress(
                    failingPlayer, ACTIVE_QUEST, progress(4).snapshot());

            // Act
            Throwable thrown = catchThrowable(persistence::saveAll);

            // Assert
            assertThat(thrown)
                    .as("save-all should report an aggregate failure after attempting every player")
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("one or more players");
            assertThat(thrown.getSuppressed())
                    .as("the aggregate should retain the original database failure")
                    .containsExactly(failure);
            verify(progressDao).saveQuestProgress(successfulPlayer, ACTIVE_QUEST, progress(2).snapshot());
        }

        @Test
        void doesNothingWithoutCachedLogs() {
            // Act
            persistence.saveAll();

            // Assert
            verifyNoInteractions(statusDao, progressDao, claimDao);
        }
    }

    @Nested
    class UnloadPlayer {

        @Test
        void removesTheLogFromTheCacheWithoutWritingIt() {
            // Arrange
            cacheLog(Map.of(ACTIVE_QUEST, QuestStatus.ACTIVE), Map.of(ACTIVE_QUEST, progress(4)));

            // Act
            persistence.unloadPlayer(player);

            // Assert
            assertThat(cache.find(player)).isEmpty();
            verifyNoInteractions(statusDao, progressDao, claimDao);
        }
    }

    /** Saves on the database thread, as the production callers do. */
    private void saveOnDatabaseThread(QuestLogPersistenceService service) {
        worker.call(() -> {
            service.savePlayer(player);
            return null;
        });
    }

    private void cacheLog(Map<QuestId, QuestStatus> statuses, Map<QuestId, QuestProgress> progress) {
        cacheLogFor(player, statuses, progress);
    }

    private void cacheLogFor(UUID owner, Map<QuestId, QuestStatus> statuses, Map<QuestId, QuestProgress> progress) {
        cache.put(QuestLog.restore(
                new PlayerQuestStatuses(owner, statuses),
                new PlayerQuestProgress(owner, progress), List.of()));
    }

    private static QuestProgress progress(int amount) {
        Map<ObjectiveKey, Integer> counts = new HashMap<>();
        counts.put(OBJECTIVE, amount);
        Map<ObjectiveKey, QuestProgressMileStone> milestones = new LinkedHashMap<>();
        milestones.put(OBJECTIVE, QuestProgressMileStone.NONE);
        return new QuestProgress(counts, milestones);
    }
}
