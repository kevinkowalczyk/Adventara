package io.github.kevinkowalczyk.adventara.quest.infrastructure.progress.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.QuestProgress;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestProgressCacheTest {

    private QuestProgressCache cache;

    @BeforeEach
    void setup() {
        PlayerDataCache playerDataCache = new PlayerDataCache();
        cache = new QuestProgressCache(playerDataCache);
    }

    @Nested
    class Put {

        @Test
        void insertsThePlayerIntoTheCache() {
            // Arrange
            UUID player = UUID.randomUUID();
            QuestProgress progress = new QuestProgress(Map.of(), Map.of());

            // Act
            cache.put(player, QuestId.of("TestQuest"), progress);

            // Assert
            assertThat(cache.get(player, QuestId.of("TestQuest")))
                    .contains(progress);
        }
    }

    @Nested
    class PutAll {

        @Test
        void insertsAllQuestProgress() {
            // Arrange
            UUID player = UUID.randomUUID();

            QuestProgress progress1 = new QuestProgress(Map.of(), Map.of());
            QuestProgress progress2 = new QuestProgress(Map.of(), Map.of());

            Map<QuestId, QuestProgress> progress = Map.of(
                    QuestId.of("Quest-1"), progress1,
                    QuestId.of("Quest-2"), progress2
            );

            // Act
            cache.putAll(new PlayerQuestProgress(player, progress));

            // Assert
            assertThat(cache.getAll(player).quests())
                    .containsExactlyInAnyOrderEntriesOf(progress);
        }
    }

    @Nested
    class Get {

        @Test
        void returnsEmptyWhenTheQuestDoesNotExist() {
            // Arrange
            UUID player = UUID.randomUUID();

            // Act
            var result = cache.get(player, QuestId.of("UnknownQuest"));

            // Assert
            assertThat(result).isEmpty();
        }
    }

    @Nested
    class GetAll {

        @Test
        void returnsAnEmptyMapWhenThePlayerDoesNotExist() {
            // Arrange
            UUID player = UUID.randomUUID();

            // Act
            var quests = cache.getAll(player).quests();

            // Assert
            assertThat(quests).isEmpty();
        }

        @Test
        void returnsAnUnmodifiableMap() {
            // Arrange
            UUID player = UUID.randomUUID();
            cache.put(player, QuestId.of("TestQuest"), new QuestProgress(Map.of(), Map.of()));
            Map<QuestId, QuestProgress> result = cache.getAll(player).quests();

            // Act & Assert
            assertThatThrownBy(() ->
                    result.put(QuestId.of("AnotherQuest"), new QuestProgress(Map.of(), Map.of()))
            ).isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    class Remove {

        @Test
        void removesThePlayerFromTheCache() {
            // Arrange
            UUID player = UUID.randomUUID();
            cache.put(player, QuestId.of("TestQuest"), new QuestProgress(Map.of(), Map.of()));

            // Assert
            assertThat(cache.getAll(player).quests())
                    .isNotEmpty();

            // Act
            Map<QuestId, QuestProgress> removed = cache.remove(player).quests();

            // Assert
            assertThat(removed).hasSize(1);
            assertThat(cache.getAll(player).quests())
                    .isEmpty();
        }

        @Test
        void dropsPendingRemovalsWhenThePlayerIsUnloaded() {
            // Arrange
            UUID player = UUID.randomUUID();
            cache.removeProgress(player, QuestId.of("TestQuest"));

            // Act
            cache.remove(player);

            // Assert
            assertThat(cache.pendingRemovals(player)).isEmpty();
        }
    }

    @Nested
    class GetAllCached {

        @Test
        void returnsAllCachedPlayers() {
            // Arrange
            UUID player1 = UUID.randomUUID();
            UUID player2 = UUID.randomUUID();
            cache.put(player1, QuestId.of("Quest-1"), new QuestProgress(Map.of(), Map.of()));
            cache.put(player2, QuestId.of("Quest-2"), new QuestProgress(Map.of(), Map.of()));

            // Act
            var cached = cache.getAllCached();

            // Assert
            assertThat(cached)
                    .extracting(PlayerQuestProgress::player)
                    .containsExactlyInAnyOrder(player1, player2);
        }
    }

    @Nested
    class RemoveProgress {

        @Test
        void remembersTheRemovalForTheNextSaveAndMarksThePlayerDirty() {
            // Arrange
            PlayerDataCache playerDataCache = new PlayerDataCache();
            QuestProgressCache dirtyAwareCache = new QuestProgressCache(playerDataCache);
            UUID player = UUID.randomUUID();
            dirtyAwareCache.putAll(new PlayerQuestProgress(player, Map.of(QuestId.of("TestQuest"), new QuestProgress(Map.of(), Map.of()))));

            // Act
            dirtyAwareCache.removeProgress(player, QuestId.of("TestQuest"));

            // Assert
            assertThat(dirtyAwareCache.get(player, QuestId.of("TestQuest"))).isEmpty();
            assertThat(dirtyAwareCache.pendingRemovals(player)).containsExactly(QuestId.of("TestQuest"));
            assertThat(playerDataCache.getDirtyPlayers()).contains(player);
        }
    }

    @Nested
    class ClearPendingRemovals {

        @Test
        void onlyForgetsRemovalsThatWereSaved() {
            // Arrange
            UUID player = UUID.randomUUID();
            cache.removeProgress(player, QuestId.of("Saved"));
            cache.removeProgress(player, QuestId.of("RemovedDuringSave"));

            // Act
            cache.clearPendingRemovals(player, Set.of(QuestId.of("Saved")));

            // Assert
            assertThat(cache.pendingRemovals(player)).containsExactly(QuestId.of("RemovedDuringSave"));
        }
    }
}
