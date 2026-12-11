package io.github.kevinkowalczyk.adventara.quest.infrastructure.status.cache;

import static org.junit.jupiter.api.Assertions.*;

import io.github.kevinkowalczyk.adventara.playerdata.cache.PlayerDataCache;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLog;
import io.github.kevinkowalczyk.adventara.quest.domain.log.QuestLogSnapshot;
import io.github.kevinkowalczyk.adventara.quest.domain.model.QuestId;
import io.github.kevinkowalczyk.adventara.quest.domain.progress.model.PlayerQuestProgress;
import io.github.kevinkowalczyk.adventara.quest.domain.status.PlayerQuestStatuses;
import io.github.kevinkowalczyk.adventara.quest.domain.status.enums.QuestStatus;
import io.github.kevinkowalczyk.adventara.testsupport.QuestStatusSetup;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QuestStatusCacheTest {

    private QuestStatusCache cache;

    @BeforeEach
    void setUp() {
        PlayerDataCache playerDataCache = new PlayerDataCache();
        cache = new QuestStatusCache(playerDataCache);
    }

    @Nested
    class Put {

        @Test
        void storesTheStatusForGet() {
            // Arrange
            UUID player = UUID.randomUUID();
            QuestId questName = QuestId.of("TestQuest");
            QuestStatus status = QuestStatus.COMPLETED;
            QuestStatusSetup.put(cache, player, questName, status);

            // Act
            Optional<QuestStatus> result = QuestStatusSetup.get(cache, player, questName);

            // Assert
            assertTrue(result.isPresent());
            assertEquals(status, result.get());
        }

        @Test
        void isNotVisibleToOtherPlayers() {
            // Arrange
            UUID player = UUID.randomUUID();
            QuestId questName = QuestId.of("TestQuest");
            QuestStatus status = QuestStatus.COMPLETED;
            QuestStatusSetup.put(cache, player, questName, status);

            // Act
            Optional<QuestStatus> result = QuestStatusSetup.get(cache, UUID.randomUUID(), questName);

            // Assert
            assertFalse(result.isPresent());
        }
    }

    @Nested
    class PutRestoredLog {

        @Test
        void storesEveryStatusOfThePlayer() {
            // Arrange
            UUID player = UUID.randomUUID();
            Map<QuestId, QuestStatus> statusMap = Map.of(QuestId.of("Quest1"), QuestStatus.COMPLETED, QuestId.of("Quest2"), QuestStatus.LOCKED);

            // Act
            cache.put(QuestLog.restore(new PlayerQuestStatuses(player, statusMap), PlayerQuestProgress.empty(player)));
            Map<QuestId, QuestStatus> result = cache.snapshotOf(player).orElseThrow().statuses().statuses();

            // Assert
            assertEquals(statusMap.size(), result.size());
            assertEquals(statusMap.get(QuestId.of("Quest1")), result.get(QuestId.of("Quest1")));
            assertEquals(statusMap.get(QuestId.of("Quest2")), result.get(QuestId.of("Quest2")));
        }
    }

    @Nested
    class Remove {

        @Test
        void removesTheStatusesOfThePlayer() {
            // Arrange
            UUID player = UUID.randomUUID();
            QuestId questName = QuestId.of("TestQuest");
            QuestStatus status = QuestStatus.COMPLETED;
            QuestStatusSetup.put(cache, player, questName, status);

            // Act
            cache.remove(player);

            // Assert
            assertTrue(cache.find(player).isEmpty());
            assertFalse(QuestStatusSetup.get(cache, player, questName).isPresent());
        }
    }

    @Nested
    class Empty {

        @Test
        void forgetsEveryPlayersStatuses() {
            // Arrange
            UUID player = UUID.randomUUID();
            QuestId questName = QuestId.of("TestQuest");
            QuestStatus status = QuestStatus.COMPLETED;
            QuestStatusSetup.put(cache, player, questName, status);

            // Act
            cache.empty();

            // Assert
            assertFalse(QuestStatusSetup.get(cache, player, questName).isPresent());
        }
    }

    @Nested
    class Get {

        @Test
        void isEmptyForAnUnknownQuest() {
            // Arrange
            UUID player = UUID.randomUUID();

            // Act
            Optional<QuestStatus> result = QuestStatusSetup.get(cache, player, QuestId.of("NonExistingQuest"));

            // Assert
            assertFalse(result.isPresent());
        }
    }

    @Nested
    class GetAllCached {

        @Test
        void listsEveryCachedPlayerWithTheirStatuses() {
            // Arrange
            UUID player1 = UUID.randomUUID();
            UUID player2 = UUID.randomUUID();
            QuestId questName1 = QuestId.of("QuestA");
            QuestId questName2 = QuestId.of("QuestB");
            QuestStatus status1 = QuestStatus.COMPLETED;
            QuestStatus status2 = QuestStatus.LOCKED;
            QuestStatusSetup.put(cache, player1, questName1, status1);
            QuestStatusSetup.put(cache, player2, questName2, status2);

            // Act
            List<QuestLogSnapshot> allCached = cache.getAllCached();

            // Assert
            assertEquals(2, allCached.size());
            Map<UUID, PlayerQuestStatuses> byPlayer = allCached.stream()
                    .map(QuestLogSnapshot::statuses)
                    .collect(Collectors.toMap(PlayerQuestStatuses::player, Function.identity()));
            assertTrue(byPlayer.containsKey(player1));
            assertTrue(byPlayer.containsKey(player2));

            assertEquals(status1, byPlayer.get(player1).statusOf(questName1).orElseThrow());
            assertEquals(status2, byPlayer.get(player2).statusOf(questName2).orElseThrow());
        }
    }
}
