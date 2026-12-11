package io.github.kevinkowalczyk.adventara.quest.infrastructure.log.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.QuestStatusDao;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestLogPersistenceServiceTest {

    private static final QuestId ACTIVE_QUEST = QuestId.of("gather_timber");
    private static final QuestId FINISHED_QUEST = QuestId.of("build_barricade");
    private static final ObjectiveKey OBJECTIVE = ObjectiveKey.of("oak_logs");

    private final UUID player = UUID.randomUUID();
    private QuestStatusCache cache;
    private QuestStatusDao statusDao;
    private QuestProgressDao progressDao;
    private QuestLogPersistenceService persistence;

    @BeforeEach
    void setup() {
        cache = new QuestStatusCache(new PlayerDataCache());
        statusDao = mock(QuestStatusDao.class);
        progressDao = mock(QuestProgressDao.class);
        persistence = new QuestLogPersistenceService(cache, statusDao, progressDao, DatabaseWorkers.inline());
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
            persistence.loadPlayer(player).join();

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
            persistence.loadPlayer(player).join();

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
            persistence.savePlayer(player);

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
            persistence.savePlayer(player);

            // Assert
            verify(progressDao).removeProgressExcept(player, Set.of());
            verify(progressDao, never()).saveQuestProgress(any(), any(), any());
        }

        @Test
        void leavesThePersistedDataOfAPlayerWithoutCachedLogUntouched() {
            // Act
            persistence.savePlayer(player);

            // Assert
            verifyNoInteractions(statusDao, progressDao);
        }

        @Test
        void propagatesDatabaseFailure() {
            // Arrange
            cacheLog(Map.of(ACTIVE_QUEST, QuestStatus.ACTIVE), Map.of(ACTIVE_QUEST, progress(4)));
            DataAccessException failure = new DataAccessException("database unavailable");
            doThrow(failure).when(statusDao).savePlayer(any());

            // Act & Assert
            assertThatThrownBy(() -> persistence.savePlayer(player)).isSameAs(failure);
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
            verifyNoInteractions(statusDao, progressDao);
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
            verifyNoInteractions(statusDao, progressDao);
        }
    }

    private void cacheLog(Map<QuestId, QuestStatus> statuses, Map<QuestId, QuestProgress> progress) {
        cacheLogFor(player, statuses, progress);
    }

    private void cacheLogFor(UUID owner, Map<QuestId, QuestStatus> statuses, Map<QuestId, QuestProgress> progress) {
        cache.put(QuestLog.restore(
                new PlayerQuestStatuses(owner, statuses),
                new PlayerQuestProgress(owner, progress)));
    }

    private static QuestProgress progress(int amount) {
        Map<ObjectiveKey, Integer> counts = new HashMap<>();
        counts.put(OBJECTIVE, amount);
        Map<ObjectiveKey, QuestProgressMileStone> milestones = new LinkedHashMap<>();
        milestones.put(OBJECTIVE, QuestProgressMileStone.NONE);
        return new QuestProgress(counts, milestones);
    }
}
