package de.htwsaar.stl.adventara.playerdata.persistence;

import de.htwsaar.stl.adventara.quest.domain.progress.milestone.QuestProgressMileStone;
import de.htwsaar.stl.adventara.quest.domain.progress.model.QuestProgress;
import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceService;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.cache.persistence.QuestProgressPersistenceServiceImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceService;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.persistence.QuestStatusPersistenceServiceImpl;
import de.htwsaar.stl.adventara.quest.infrastructure.status.database.QuestStatusDao;
import de.htwsaar.stl.adventara.skills.domain.model.Skill;
import de.htwsaar.stl.adventara.skills.domain.model.SkillType;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.SkillCache;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import de.htwsaar.stl.adventara.skills.infrastructure.cache.persistence.SkillPersistenceServiceImpl;
import de.htwsaar.stl.adventara.skills.infrastructure.database.SkillsDao;
import org.jooq.exception.DataAccessException;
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

    @Test
    void skillSaveAll_ShouldAttemptRemainingPlayersAndReportFailuresAfterwards() {
        // Arrange
        UUID failingPlayer = UUID.randomUUID();
        UUID successfulPlayer = UUID.randomUUID();
        SkillCache cache = mock(SkillCache.class);
        SkillsDao dao = mock(SkillsDao.class);
        SkillPersistenceService service = new SkillPersistenceServiceImpl(cache, dao, Runnable::run);
        Map<UUID, Map<SkillType, Skill>> cached = new LinkedHashMap<>();
        cached.put(failingPlayer, Map.of(SkillType.COMBAT, skill(SkillType.COMBAT)));
        cached.put(successfulPlayer, Map.of(SkillType.MINING, skill(SkillType.MINING)));
        when(cache.getAllCached()).thenReturn(cached);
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

    @Test
    void progressSaveAll_ShouldAttemptRemainingPlayersAndReportFailuresAfterwards() {
        UUID failingPlayer = UUID.randomUUID();
        UUID successfulPlayer = UUID.randomUUID();
        QuestProgressCache cache = mock(QuestProgressCache.class);
        QuestProgressDao dao = mock(QuestProgressDao.class);
        QuestProgressPersistenceService service =
                new QuestProgressPersistenceServiceImpl(dao, cache, Runnable::run);
        QuestProgress progress = progress();
        Map<UUID, Map<String, QuestProgress>> cached = new LinkedHashMap<>();
        cached.put(failingPlayer, Map.of("failing-quest", progress));
        cached.put(successfulPlayer, Map.of("successful-quest", progress));
        when(cache.getAllCached()).thenReturn(cached);
        when(cache.getAll(failingPlayer)).thenReturn(cached.get(failingPlayer));
        when(cache.getAll(successfulPlayer)).thenReturn(cached.get(successfulPlayer));
        DataAccessException failure = new DataAccessException("progress save failed");
        doThrow(failure).when(dao).saveQuestProgress(
                failingPlayer,
                "failing-quest",
                progress.snapshot()
        );

        Throwable thrown = catchThrowable(service::saveAll);

        assertAggregatedFailure(thrown, failure);
        verify(dao).saveQuestProgress(
                successfulPlayer,
                "successful-quest",
                progress.snapshot()
        );
    }

    @Test
    void statusSaveAll_ShouldAttemptRemainingPlayersAndReportFailuresAfterwards() {
        UUID failingPlayer = UUID.randomUUID();
        UUID successfulPlayer = UUID.randomUUID();
        QuestStatusCache cache = mock(QuestStatusCache.class);
        QuestStatusDao dao = mock(QuestStatusDao.class);
        QuestStatusPersistenceService service =
                new QuestStatusPersistenceServiceImpl(cache, dao, Runnable::run);
        Map<UUID, Map<String, QuestStatus>> cached = new LinkedHashMap<>();
        cached.put(failingPlayer, Map.of("failing-quest", QuestStatus.ACTIVE));
        cached.put(successfulPlayer, Map.of("successful-quest", QuestStatus.READY));
        when(cache.getAllCached()).thenReturn(cached);
        DataAccessException failure = new DataAccessException("status save failed");
        doThrow(failure).when(dao).savePlayer(failingPlayer, cached.get(failingPlayer));

        Throwable thrown = catchThrowable(service::saveAll);

        assertAggregatedFailure(thrown, failure);
        verify(dao).savePlayer(successfulPlayer, cached.get(successfulPlayer));
    }

    private Skill skill(SkillType type) {
        return new Skill(2, 40, type);
    }

    private QuestProgress progress() {
        return new QuestProgress(
                Map.of("objective", 4),
                Map.of("objective", QuestProgressMileStone.NONE)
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
