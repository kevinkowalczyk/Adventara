package de.htwsaar.stl.questplugin.status.persistence;

import de.htwsaar.stl.questplugin.status.cache.QuestStatusCache;
import de.htwsaar.stl.questplugin.status.cache.persistence.QuestStatusPersistenceService;
import de.htwsaar.stl.questplugin.status.cache.persistence.QuestStatusPersistenceServiceImpl;
import de.htwsaar.stl.questplugin.status.database.QuestStatusDao;
import de.htwsaar.stl.questplugin.status.enums.QuestStatus;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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
