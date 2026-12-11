package io.github.kevinkowalczyk.adventara.playerdata.persistence;

import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.skills.domain.model.PlayerSkills;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.QuestStatusDao;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDao;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class PersistenceSaveAllTest {

    @Nested
    class SkillSaveAll {

        @Test
        void attemptsRemainingPlayersAndReportsFailuresAfterwards() {
            // Arrange
            UUID failingPlayer = UUID.randomUUID();
            UUID successfulPlayer = UUID.randomUUID();
            SkillCache cache = mock(SkillCache.class);
            SkillsDao dao = mock(SkillsDao.class);
            SkillPersistenceService service = new SkillPersistenceService(cache, dao, DatabaseWorkers.inline());
            Map<UUID, Map<SkillType, Skill>> cached = new LinkedHashMap<>();
            cached.put(failingPlayer, Map.of(SkillType.COMBAT, skill(SkillType.COMBAT)));
            cached.put(successfulPlayer, Map.of(SkillType.MINING, skill(SkillType.MINING)));
            when(cache.getAllCached()).thenReturn(cached.entrySet().stream()
                    .map(entry -> new PlayerSkills(entry.getKey(), entry.getValue()))
                    .toList());
            when(cache.getSkills(failingPlayer))
                    .thenReturn(Optional.of(List.copyOf(cached.get(failingPlayer).values())));
            when(cache.getSkills(successfulPlayer))
                    .thenReturn(Optional.of(List.copyOf(cached.get(successfulPlayer).values())));
            DataAccessException failure = new DataAccessException("skill save failed");
            doThrow(failure).when(dao).saveSkills(eq(failingPlayer), anyCollection());

            // Act
            Throwable thrown = catchThrowable(service::saveAll);

            // Assert
            assertAggregatedFailure(thrown, failure);
            verify(dao).saveSkills(eq(successfulPlayer), anyCollection());
        }
    }

    @Nested
    class ProgressSaveAll {

        @Test
        void attemptsRemainingPlayersAndReportsFailuresAfterwards() {
            // Arrange
            UUID failingPlayer = UUID.randomUUID();
            UUID successfulPlayer = UUID.randomUUID();
            QuestProgressCache cache = mock(QuestProgressCache.class);
            QuestProgressDao dao = mock(QuestProgressDao.class);
            QuestProgressPersistenceService service =
                    new QuestProgressPersistenceService(dao, cache, DatabaseWorkers.inline());
            QuestProgress progress = progress();
            Map<UUID, Map<QuestId, QuestProgress>> cached = new LinkedHashMap<>();
            cached.put(failingPlayer, Map.of(QuestId.of("failing-quest"), progress));
            cached.put(successfulPlayer, Map.of(QuestId.of("successful-quest"), progress));
            when(cache.getAllCached()).thenReturn(cached.entrySet().stream()
                    .map(entry -> new PlayerQuestProgress(entry.getKey(), entry.getValue()))
                    .toList());
            when(cache.getAll(failingPlayer)).thenReturn(new PlayerQuestProgress(failingPlayer, cached.get(failingPlayer)));
            when(cache.getAll(successfulPlayer)).thenReturn(new PlayerQuestProgress(successfulPlayer, cached.get(successfulPlayer)));
            DataAccessException failure = new DataAccessException("progress save failed");
            doThrow(failure).when(dao).saveQuestProgress(
                    failingPlayer,
                    QuestId.of("failing-quest"),
                    progress.snapshot()
            );

            // Act
            Throwable thrown = catchThrowable(service::saveAll);

            // Assert
            assertAggregatedFailure(thrown, failure);
            verify(dao).saveQuestProgress(
                    successfulPlayer,
                    QuestId.of("successful-quest"),
                    progress.snapshot()
            );
        }
    }

    @Nested
    class StatusSaveAll {

        @Test
        void attemptsRemainingPlayersAndReportsFailuresAfterwards() {
            // Arrange
            UUID failingPlayer = UUID.randomUUID();
            UUID successfulPlayer = UUID.randomUUID();
            QuestStatusCache cache = mock(QuestStatusCache.class);
            QuestStatusDao dao = mock(QuestStatusDao.class);
            QuestStatusPersistenceService service =
                    new QuestStatusPersistenceService(cache, dao, DatabaseWorkers.inline());
            Map<UUID, Map<QuestId, QuestStatus>> cached = new LinkedHashMap<>();
            cached.put(failingPlayer, Map.of(QuestId.of("failing-quest"), QuestStatus.ACTIVE));
            cached.put(successfulPlayer, Map.of(QuestId.of("successful-quest"), QuestStatus.READY));
            when(cache.getAllCached()).thenReturn(cached.entrySet().stream()
                    .map(entry -> new PlayerQuestStatuses(entry.getKey(), entry.getValue()))
                    .toList());
            DataAccessException failure = new DataAccessException("status save failed");
            doThrow(failure).when(dao).savePlayer(new PlayerQuestStatuses(failingPlayer, cached.get(failingPlayer)));

            // Act
            Throwable thrown = catchThrowable(service::saveAll);

            // Assert
            assertAggregatedFailure(thrown, failure);
            verify(dao).savePlayer(new PlayerQuestStatuses(successfulPlayer, cached.get(successfulPlayer)));
        }
    }

    private Skill skill(SkillType type) {
        return new Skill(2, 40, type);
    }

    private QuestProgress progress() {
        return new QuestProgress(
                Map.of(ObjectiveKey.of("objective"), 4),
                Map.of(ObjectiveKey.of("objective"), QuestProgressMileStone.NONE)
        );
    }

    private void assertAggregatedFailure(Throwable thrown, DataAccessException failure) {
        assertThat(thrown)
                .as("save-all should report an aggregate failure after attempting every player")
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("one or more players");
        assertThat(thrown.getSuppressed())
                .as("the aggregate should retain the original database failure")
                .containsExactly(failure);
    }
}
