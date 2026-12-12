package io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseTransactions;
import io.github.kevinkowalczyk.adventara.shared.infrastructure.persistence.DatabaseWorker;
import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDao;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import io.github.kevinkowalczyk.adventara.testsupport.TestDatabase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class SkillPersistenceLookupTest {

    @RegisterExtension
    final TestDatabase database = TestDatabase.inMemory();

    @Test
    void savesOnlyTheSelectedPlayersSkills() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        SkillCache cache = mock(SkillCache.class);
        SkillsDao dao = mock(SkillsDao.class);
        when(cache.getSkills(playerId)).thenReturn(Optional.of(List.of(new Skill(5, 120, SkillType.MINING))));
        DatabaseWorker worker = DatabaseWorkers.inline();
        SkillPersistenceService service = new SkillPersistenceService(
                cache, dao, new DatabaseTransactions(database.dsl(), worker), worker);

        // Act
        worker.call(() -> {
            service.savePlayer(playerId);
            return null;
        });

        // Assert
        verify(dao).saveSkills(playerId, List.of(new SkillSnapshot(5, 120, SkillType.MINING)));
        verify(cache).getSkills(playerId);
        verifyNoMoreInteractions(cache);
    }
}
