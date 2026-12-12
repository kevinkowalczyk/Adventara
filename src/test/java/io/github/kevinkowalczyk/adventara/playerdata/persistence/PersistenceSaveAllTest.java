package io.github.kevinkowalczyk.adventara.playerdata.persistence;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseTransactions;
import io.github.kevinkowalczyk.adventara.skills.domain.model.PlayerSkills;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence.SkillPersistenceService;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDao;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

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

        @RegisterExtension
        final TestDatabase database = TestDatabase.inMemory();

        @Test
        void attemptsRemainingPlayersAndReportsFailuresAfterwards() {
            // Arrange
            UUID failingPlayer = UUID.randomUUID();
            UUID successfulPlayer = UUID.randomUUID();
            SkillCache cache = mock(SkillCache.class);
            SkillsDao dao = mock(SkillsDao.class);
            var worker = DatabaseWorkers.inline();
            SkillPersistenceService service = new SkillPersistenceService(
                    cache, dao, new DatabaseTransactions(database.dsl(), worker), worker);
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

    private Skill skill(SkillType type) {
        return new Skill(2, 40, type);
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
