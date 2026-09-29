package de.htwsaar.stl.adventara.quest.infrastructure.status.cache.persistence;

import de.htwsaar.stl.adventara.quest.domain.status.enums.QuestStatus;
import de.htwsaar.stl.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import de.htwsaar.stl.adventara.quest.infrastructure.status.database.QuestStatusDao;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class QuestStatusPersistenceServiceTest {

    private QuestStatusCache statusCache;
    private QuestStatusDao statusDao;
    private QuestStatusPersistenceService persistenceService;

    @BeforeEach
    void setup() {
        statusCache = mock(QuestStatusCache.class);
        statusDao = mock(QuestStatusDao.class);
        persistenceService = new QuestStatusPersistenceServiceImpl(
                statusCache,
                statusDao,
                Runnable::run
        );
    }

    @Test
    void savePlayer_ShouldPropagateDatabaseFailure() {
        UUID player = UUID.randomUUID();
        Map<String, QuestStatus> statuses = Map.of("quest", QuestStatus.ACTIVE);
        DataAccessException failure = new DataAccessException("database unavailable");
        when(statusCache.getAll(player)).thenReturn(statuses);
        doThrow(failure).when(statusDao).savePlayer(player, statuses);

        assertThatThrownBy(() -> persistenceService.savePlayer(player))
                .isSameAs(failure);
    }
}
