package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.persistence;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache.QuestStatusCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.status.database.QuestStatusDao;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import java.util.Map;
import java.util.UUID;
import org.jooq.exception.DataAccessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuestStatusPersistenceServiceTest {

    private QuestStatusCache statusCache;
    private QuestStatusDao statusDao;
    private QuestStatusPersistenceService persistenceService;

    @BeforeEach
    void setup() {
        statusCache = mock(QuestStatusCache.class);
        statusDao = mock(QuestStatusDao.class);
        persistenceService = new QuestStatusPersistenceService(
                statusCache,
                statusDao,
                DatabaseWorkers.inline()
        );
    }

    @Test
    void propagatesDatabaseFailure() {
        // Arrange
        UUID player = UUID.randomUUID();
        Map<QuestId, QuestStatus> statuses = Map.of(QuestId.of("quest"), QuestStatus.ACTIVE);
        DataAccessException failure = new DataAccessException("database unavailable");
        when(statusCache.getAll(player)).thenReturn(new PlayerQuestStatuses(player, statuses));
        doThrow(failure).when(statusDao).savePlayer(new PlayerQuestStatuses(player, statuses));

        // Act & Assert
        assertThatThrownBy(() -> persistenceService.savePlayer(player))
                .isSameAs(failure);
    }
}
