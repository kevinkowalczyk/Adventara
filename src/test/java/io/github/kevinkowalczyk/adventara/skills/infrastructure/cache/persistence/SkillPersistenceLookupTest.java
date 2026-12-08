package io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.persistence;

import io.github.kevinkowalczyk.adventara.skills.domain.model.Skill;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillSnapshot;
import io.github.kevinkowalczyk.adventara.skills.domain.model.SkillType;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.cache.SkillCache;
import io.github.kevinkowalczyk.adventara.skills.infrastructure.database.SkillsDao;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class SkillPersistenceLookupTest {

    @Test
    void savePlayer_ShouldReadOnlyTheSelectedPlayersSkills() {
        // Arrange
        UUID playerId = UUID.randomUUID();
        SkillCache cache = mock(SkillCache.class);
        SkillsDao dao = mock(SkillsDao.class);
        when(cache.getSkills(playerId)).thenReturn(Optional.of(List.of(new Skill(5, 120, SkillType.MINING))));
        SkillPersistenceService service = new SkillPersistenceServiceImpl(cache, dao, DatabaseWorkers.inline());

        // Act
        service.savePlayer(playerId);

        // Assert
        verify(dao).saveSkills(playerId, List.of(new SkillSnapshot(5, 120, SkillType.MINING)));
        verify(cache).getSkills(playerId);
        verifyNoMoreInteractions(cache);
    }
}
