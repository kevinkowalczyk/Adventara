package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.model.objective.ObjectiveKey;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache.QuestProgressCache;
import io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.database.QuestProgressDao;
import io.github.kevinkowalczyk.adventara.testsupport.DatabaseWorkers;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestProgressPersistenceServiceTest {

    private static final QuestId QUEST = QuestId.of("gather_timber");

    private final UUID player = UUID.randomUUID();
    private final QuestProgressDao dao = mock(QuestProgressDao.class);
    private final QuestProgressCache cache = new QuestProgressCache(new PlayerDataCache());
    private final QuestProgressPersistenceService persistence =
            new QuestProgressPersistenceService(dao, cache, DatabaseWorkers.inline());

    @Nested
    class SavePlayer {

        @Test
        void deletesTheRemovedQuestBeforeWritingItsRestartedTracker() {
            // Arrange
            cache.putAll(PlayerQuestProgress.empty(player));
            cache.removeProgress(player, QUEST);
            cache.put(player, QUEST, new QuestProgress(new HashMap<>(Map.of(ObjectiveKey.of("logs"), 3)), new HashMap<>()));

            // Act
            persistence.savePlayer(player);

            // Assert
            var order = inOrder(dao);
            order.verify(dao).removeProgress(player, QUEST);
            order.verify(dao).saveQuestProgress(eq(player), eq(QUEST), any());
            assertThat(cache.pendingRemovals(player)).isEmpty();
        }

        @Test
        void keepsTheRemovalPendingWhenTheSaveFails() {
            // Arrange
            cache.putAll(PlayerQuestProgress.empty(player));
            cache.removeProgress(player, QUEST);
            doThrow(new IllegalStateException("database unavailable")).when(dao).removeProgress(player, QUEST);

            // Act & Assert
            assertThatThrownBy(() -> persistence.savePlayer(player)).isInstanceOf(IllegalStateException.class);

            assertThat(cache.pendingRemovals(player)).containsExactly(QUEST);
        }
    }
}
